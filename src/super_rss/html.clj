(ns super-rss.html
  (:require [clojure.string :as string]
            [super-rss.error :as error]
            [super-rss.http :as http]
            [net.cgrand.enlive-html :as html]
            [net.cgrand.xml :as xml]
            [super-rss.date :as date]
            [super-rss.hickory-zipper :as hickory-zipper]))

(defn- fetch-body
  "Fetch an url and return its body. An error page is not content: it is raised as a
   classified exception, see `super-rss.error`."
  [url headers {:keys [timeout]}]
  (let [response (http/get url {:headers headers :timeout-ms timeout})]
    (when (error/classify-response response)
      (throw (error/response-error url response)))
    (:body response)))

(defn fetch
  "Fetch an url and return and enlive version of the body"
  ([url headers] (fetch url headers nil))
  ([url headers opts]
   (when-let [body (fetch-body url headers opts)]
     (html/html-snippet body))))

(defn- body->content-tree [body root-url]
  (hickory-zipper/cleanup-anchors (hickory-zipper/string->zipper body) root-url))

(defn fetch-hickory
  "Fetch an url and return and enlive version of the body"
  ([url http-headers] (fetch-hickory url http-headers nil))
  ([url http-headers opts]
   (when-let [body (fetch-body url http-headers opts)]
     (body->content-tree body url))))


; ~ Parsing ====================================================================

(defn- clean-title
  "Remove common noise present in HTML page"
  [title]
  (when (string? title)
    (let [[cleaned] (string/split title #"\s*\|\s*" 2)]
      (when cleaned
        (string/trim cleaned)))))

(defn get-page-title [content]
  (->> (html/select content [:title])
       first
       html/text))

(defn get-page-description [content]
  (->> (html/select content [:meta])
       (filter (fn [{:keys [attrs]}] (or (= "description"    (:name attrs))
                                         (= "og:description" (:property attrs)))))
       first
       :attrs
       :content))

(defn get-page-date
  "Search for a text element containing what looks like a date"
  [content]
  (->> (html/select content #{[:div] [:p] [:span]})
       (map html/text)
       (remove empty?)
       (map string/trim)
       (map #(subs % 0 (min 50 (count %))))
       (some #(when (date/str->date %) (date/str->date %)))))

(defn- title+description [content]
  {:title       (some-> (get-page-title content) string/trim clean-title)
   :description (some-> (get-page-description content) string/trim)})

(defn extract-simple-html-meta
  "Return the title and description of a webpage, both nil when it answers with an HTTP error.
   Raises when there is no answer at all."
  ([url] (extract-simple-html-meta url nil))
  ([url opts]
   (try
     (title+description (fetch url {"User-Agent" "super-rss title+description-finder"} opts))
     (catch Exception e
       ; Only a response is classified by `fetch`, a network exception comes through as is
       (if (error/classified? e)
         {:title nil :description nil}
         (throw e))))))

(defn extract-html-meta
  "Return the minimal expected element for a RSS feed: title, description, published-date, link.
   Raises when the page answers with an HTTP error."
  ([url] (extract-html-meta url nil))
  ([url opts]
   (let [content (fetch url {"User-Agent" "super-rss build-rss-from-html"} opts)
         date    (get-page-date content)]
     (assoc (title+description content)
            :published-date (when date (date/local-date->date date))
            :link url))))

(defn text
  "Returns the text value of a node join separated by a whitespace.
   A variation of net.cgrand.enlive-html/text"
  {:tag String}
  [node]
  (cond
    (string? node) node
    (xml/tag? node) (string/join " " (map text (:content node)))
    :else ""))
