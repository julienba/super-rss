(ns super-rss.impl.sitemap
  "Best effort to transform a sitemap into an RSS feed.
   This idea is to continiously improve it by adding more and more heuristics,
   as the specification (https://www.sitemaps.org/protocol.html) is not always followed and the matching by prefix is lackluster."
  (:require clojure.instant
            [clojure.tools.logging :as log]
            [clojure.string :as string]
            [clojure.xml :as xml]
            [net.cgrand.enlive-html :as html]
            [super-rss.robots-txt :as robots-txt]
            [super-rss.html :as rss.html]
            [super-rss.http :as http]
            [super-rss.impl.common :as common]
            [super-rss.util :as util]))

(defn- find-sitemap-url-in-robots-contents [base-url robots-vec]
  (let [urls (map :value (filter #(re-find #"^Sitemap$|^sitemap$" (:key %)) robots-vec))
        _ (when (< 1 (count urls))
            (log/infof "Multiple sitemaps found %s" (pr-str urls)))
        best-url (first (filter #(re-find common/article-prefix (string/replace-first % base-url "")) urls))]
    (if best-url
      best-url
      (first urls))))

(defn- find-sitemap-url-in-robots
  "Look in the robots.txt if there is a sitemap defined"
  [base-url opts]
  (when-let [robots-vec (robots-txt/get-robots-txt base-url opts)]
    (find-sitemap-url-in-robots-contents base-url robots-vec)))

(defn- find-sitemap-url-in-html
  "Look if the sitemap is specify in the html head"
  [base-url opts]
  (let [content (rss.html/fetch (str base-url "/") {"User-Agent" "super-rss sitemap-finder"} opts)]
    (when-let [url (->> (html/select content [:head :link])
                        (filter (fn [{:keys [attrs]}] (= "sitemap" (:rel attrs))))
                        first
                        :attrs :href)]
      (if (string/starts-with? url "/")
        (str base-url url)
        url))))

(defn- body-looks-like-xml?
  "A sitemap path very often answers 200 with an SPA shell or a soft-404 HTML page.
   Only a body opening on an XML declaration or a sitemap root is worth parsing."
  [body]
  (when body
    (re-find #"(?i)^[\s\uFEFF]*(<\?xml|<urlset|<sitemapindex)" body)))

(defn- find-classic-sitemap-url
  "Give a try to a classic sitemap URL"
  [base-url {:keys [timeout]}]
  (let [url (str base-url "/sitemap.xml")
        {:keys [status body]} (http/get url {:throw-on-error false :timeout-ms timeout})]
    ; Plenty of sites answer this path with their SPA shell or a soft-404 page
    (when (and (= 200 status) (body-looks-like-xml? body))
      url)))

(defn- find-sitemap-url
  "Look for a sitemap in robots.txt, in the homepage, then at the classic URL. A robots.txt or
   a homepage that cannot be read does not stop the search. Without a sitemap, the failure of
   the homepage is raised when it is the `url` asked for: about any other page it says nothing."
  [url opts]
  (let [base-url (util/get-base-url url)]
    (or (try
          (find-sitemap-url-in-robots base-url opts)
          (catch Exception e
            (log/infof "Cannot read robots.txt of %s: %s" base-url (ex-message e))))
        (let [[sitemap-url failure] (try
                                      [(find-sitemap-url-in-html base-url opts)]
                                      (catch Exception e
                                        (log/infof "Cannot read homepage %s: %s" base-url (ex-message e))
                                        [nil e]))]
          (or sitemap-url
              (find-classic-sitemap-url base-url opts)
              (when (and failure (= base-url (string/replace url #"/$" "")))
                (throw failure)))))))

(defn- parse-xml-string
  "Parse a sitemap body, or return nil when it is not XML or is malformed.
   A sitemap that cannot be parsed degrades to \"no sitemap\" instead of throwing
   through the whole strategy cascade."
  [s]
  (when (body-looks-like-xml? s)
    (try
      (xml/parse (java.io.ByteArrayInputStream. (.getBytes s)))
      (catch Exception e
        (log/infof "Sitemap body is not parsable XML: %s" (ex-message e))
        nil))))

(defn- fetch-sitemap [url {:keys [timeout]}]
  (let [{:keys [status body]} (http/get url {:throw false
                                             :timeout-ms timeout
                                             :headers {"User-Agent" "super-rss sitemap-reader"}})]
    (when (= 200 status)
      (when-let [sitemap (parse-xml-string body)]
        (let [content-list (:content sitemap)
              url-list (for [{:keys [content]} content-list
                             :let [url (->> content (filter #(= :loc (:tag %))) first :content first)
                                   lastmod (->> content (filter #(= :lastmod (:tag %))) first :content first)]]
                         {:url url
                          ; Sometimes the date is accurate, sometimes no
                          :lastmod (when lastmod
                                     (try
                                       (clojure.instant/read-instant-date lastmod)
                                       (catch Exception _)))})]
          (->> url-list
               ; A <url> without a <loc> yields no URL and is nothing but an NPE downstream
               (remove #(nil? (:url %)))
               (sort-by :lastmod)
               (reverse)))))))

(defn- sitemap-url->sitemap-contents
  [url opts]
  (let [sitemap-contents (fetch-sitemap url opts)]
    (mapcat #(if (string/ends-with? (:url %) ".xml") ; sitemap can be in .gz, which is not supported right now
               (fetch-sitemap (:url %) opts) ; It also parse the first "inner" sitemap (ie. a sitemap referring another sitemap)
               [%])
            sitemap-contents)))

(def page-crawl-limit 3)

(def ^:private page-attempt-limit
  "Articles requested at most to find `page-crawl-limit` of them, as a sitemap can list dead ones"
  10)

(defn- url->title
  "Extract a title from a URL path"
  [url]
  (when url
    (try
      (let [url-str (string/trim url)
            ;; Remove protocol and domain
            path (-> url-str
                     (string/replace #"^https?://[^/]+" "")
                     (string/replace #"[?#].*$" "")) ; Remove query params and fragments
            ;; Get the last meaningful path segment
            segments (-> path
                         (string/replace #"/$" "") ; Remove trailing slash
                         (string/split #"/"))
            last-segment (or (last (remove string/blank? segments)) "")
            ;; Clean up the segment
            cleaned (-> last-segment
                        (string/replace #"\.html?$" "") ; Remove .html or .htm
                        (string/replace #"\.[a-z]+$" "") ; Remove other extensions
                        (string/replace #"[-_]" " ") ; Replace separators with spaces
                        string/trim)]
        (when (seq cleaned)
          ;; Capitalize each word
          (->> (string/split cleaned #"\s+")
               (map string/capitalize)
               (string/join " "))))
      (catch Exception _
        nil))))

(defn- cleanup-titles
  "When all titles are the same use the URL to 'infer' the title.
   By infer I mean than an URL like https://www.ohpen.com/latest-insights/article/ohpen-and-ortec-finance-join-forces-to-bring-innovation-to-pensions
   should become 'Ohpen and ortec finance join forces to bring innovation to pensions"
  [sitemap-data]
  (when (seq sitemap-data)
    (let [titles (map :title sitemap-data)
          all-same? (or (every? nil? titles)
                        (every? string/blank? titles)
                        (and (seq titles)
                             (apply = (remove nil? titles))))]
      (if all-same?
        (map (fn [item]
               (if-let [url-title (url->title (:link item))]
                 (assoc item :title url-title)
                 item))
             sitemap-data)
        sitemap-data))))

(defn- gone? [status]
  (contains? #{404 410} status))

(defn- article-entry
  "The feed entry of an article listed in the sitemap, or nil when there is nothing to show.
   An article that answers with an error other than gone exists: it is described by what the
   sitemap says of it."
  [{:keys [url lastmod]} opts]
  (try
    (cond-> (rss.html/extract-html-meta url opts)
      lastmod (assoc :published-date lastmod))
    (catch Exception e
      ; Sitemap can contains non-working page (404, redirect loop, etc)
      (log/infof e "Fail to parse URL %s" url)
      ; There is no status when the page did not answer at all
      (when-let [status (:status (ex-data e))]
        (when-not (gone? status)
          {:title (url->title url)
           :description nil
           :published-date lastmod
           :link url})))))

(defn poor-man-rss
  "Try to create an RSS feed using the sitemap.
   Limitation:
   - page has to match common/blog-url?
   - read only the first pages (arbitrary limit to avoid crawling too much of a website)"
  [url {:keys [handlers] :as opts}]
  (let [base-url (util/get-base-url url)
        sitemap-url (if (string/ends-with? url ".xml")
                      url
                      (find-sitemap-url url opts))
        data (cond
               (nil? sitemap-url)
               (log/debugf "Cannot find sitemap for %s" url)

               ; TODO if it's a folder it might crash but let's implement it the next time
               ;; I encounter it or dig the protocol https://www.sitemaps.org/protocol.html
               ;;  (not (string/ends-with? sitemap-url ".xml"))
               ;;  (log/infof "Sitemap type not supported %s" sitemap-url)

               :else

               (when-let [sitemap-contents (sitemap-url->sitemap-contents sitemap-url opts)]
                 (let [sitemap-contents-filter (->> sitemap-contents
                                                    (remove #(nil? (:url %)))
                                                    (filter #(re-find common/article-prefix (string/replace-first (:url %) base-url ""))))
                       urls-prefixed? (< 2 (count sitemap-contents-filter))
                       clean-sitemap-contents (if urls-prefixed?
                                                sitemap-contents-filter
                                                sitemap-contents)
                       clean-sitemap-contents (->> clean-sitemap-contents
                                                   (remove nil?)
                                                   (remove #(nil? (:url %)))
                                                   (filter #(common/blog-url? (:url %))))]
                   (->> clean-sitemap-contents
                        (map #(update % :url (fn [url] (some-> url string/trim))))
                        ; Remove page already ingest
                        (remove (fn [{:keys [url]}]
                                  (if-let [f (:already-ingest? handlers)]
                                    (f url)
                                    false)))
                        ; `take` also makes sure the articles are fetched one by one: its result is
                        ; never chunked, so no more than needed are requested
                        (take page-attempt-limit)
                        (keep #(article-entry % opts))
                        (take page-crawl-limit)
                        (cleanup-titles)))))]
    {:data data
     :url sitemap-url}))

;; Good regresion test:
;; - "https://design.google": return a 308 and articles are prefix by the unusual '/library'
;; - https://rasa.com robots.txt use sitemap instead of Sitemap and there are multiple sitemap

