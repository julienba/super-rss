(ns super-rss.impl.smart-links
  (:require clojure.set
            [clojure.string :as string]
            [clojure.zip :as z]
            [hickory.select :as hs]
            [net.cgrand.enlive-html :as html]
            [super-rss.date :as date]
            [super-rss.html :as rss.html]
            [super-rss.impl.common :as common]
            [super-rss.util :as util]))

(defn pagination-link?
  "Check if a link is a pagination link based on URL pattern and text"
  [href title]
  (let [href-lower (string/lower-case href)
        title-lower (string/lower-case (or title ""))
        pagination-url-patterns [#"/page/\d+"
                                 #"/p/\d+"
                                 #"/posts/\d+"
                                 #"/articles/\d+"
                                 #"/blog/\d+"
                                 #"/news/\d+"
                                 #"/insights/\d+"
                                 #"/\d+$"
                                 #"/page-\d+"
                                 #"/p-\d+"
                                 #"\?page=\d+"]
        pagination-text-patterns [#"^next\s*[→>]?$"
                                  #"^previous\s*[←<]?$"
                                  #"^page\s*\d+$"
                                  #"^\d+$"
                                  #"^older\s*posts?$"
                                  #"^newer\s*posts?$"
                                  #"^load\s*more$"
                                  #"^show\s*more$"
                                  #"^more\s*posts?$"
                                  #"^earlier\s*posts?$"
                                  #"^later\s*posts?$"]]
    (or
     (some #(re-find % href-lower) pagination-url-patterns)
     (some #(re-find % title-lower) pagination-text-patterns))))

(defn find-all-links
  [root-url content]
  (->> (hs/select (hs/child (hs/tag :a)) content)
       (remove #(= "nofollow" (get-in % [:attrs :rel]))) ; be a good Netizen
       (map #(get-in % [:attrs :href]))
       (common/cleanup-urls root-url)))

(def min-length-anchor-href 10)
(def min-length-anchor-content 12)

(def ^:private cta-phrases
  "(?:read more|continue reading|learn more)")

(def ^:private standalone-cta-re
  (re-pattern (str "(?i)^" cta-phrases "$")))

(def ^:private separated-cta-re
  (re-pattern (str "(?i)\\s*[-–—|·•→]+\\s*" cta-phrases "$")))

(def ^:private punctuated-cta-re
  (re-pattern (str "(?i)(?<=[.!?])\\s+" cta-phrases "$")))

(def ^:private capitalized-cta-re
  #"\s+(?:Read more|READ MORE|Continue reading|CONTINUE READING|Learn more|LEARN MORE)$")

(defn- strip-cta-suffix [s]
  (-> s
      (string/replace standalone-cta-re "")
      (string/replace separated-cta-re "")
      (string/replace punctuated-cta-re "")
      (string/replace capitalized-cta-re "")))

(defn- clean-title
  "Clean and normalize title text by removing common unwanted patterns"
  [s]
  (some-> s
          string/trim
          ;; Remove newlines and normalize whitespace
          (string/replace #"\n" "")
          (string/replace #"\s+" " ")
          ;; Remove common category/navigation patterns (only specific ones)
          (string/replace #"\s*[-→]\s*[-→]\s*(Product|Insight|Blog|News|Articles)$" "") ; " - → - Product" or " - → - Insight"
          (string/replace #"\s*→\s*(Product|Insight|Blog|News|Articles)$" "") ; " → Product" or " → Insight"
          ;; Remove leading/trailing dates (and optional trailing author after a date)
          date/strip-edge-dates
          ;; Remove common navigation text
          strip-cta-suffix
          ;; Remove common blog navigation patterns (only at the end)
          (string/replace #"\s*[-–]\s*Blog\s*$" "")
          (string/replace #"\s*[-–]\s*News\s*$" "")
          (string/replace #"\s*[-–]\s*Articles\s*$" "")
          (string/replace #"\s*[-–]\s*Insights\s*$" "")
          ;; Clean up any remaining extra whitespace
          string/trim
          ;; Don't return empty strings
          (as-> s (when-not (string/blank? s) s))))

(defn- clean-string [s]
  (some-> s
          string/trim
          (string/replace #"\n" "")
          ;; Replace long empty space => side effect of not find the right element
          (string/replace #"\s\s\s+" " - ")))

(defn- search-for-extra-content
  "Try to find the title description and date"
  [content]
  (let [text-like-contents (html/select content #{[:div] [:p] [:span] [:h3] [:h4] [:h5] [:em] [:li]})
        text-contents (->> text-like-contents
                           (remove #(some map? (:content %)))
                           (map html/text)
                           (map string/trim)
                           (remove string/blank?))
        long-texts (->> text-contents
                        (filter #(< min-length-anchor-content (count %)))
                        (sort))
        date (->> text-contents
                  (map #(subs % 0 (min 50 (count %))))
                  (some #(when (date/str->date %) (date/str->date %))))
        raw-title (first long-texts)
        raw-description (when (< 1 (count long-texts))
                          (->> long-texts
                               (sort-by count)
                               last))]
    {:title (clean-string raw-title)
     :description (clean-string raw-description)
     :description-candidate (some-> (or raw-description raw-title)
                                    (string/replace #"\s+" " ")
                                    string/trim)
     :date date}))

(defn- comp-content-length
  [a b]
  (if (< (-> a :content first count) (-> b :content first count))
    1
    0))

(def ^:private heading-rank
  {:h1 1 :h2 2 :h3 3 :h4 4 :h5 5 :h6 6})

(def ^:private heading-selector
  (set (map vector (keys heading-rank))))

(def ^:private ignored-title-tags
  #{:time :script :style :svg :noscript})

(def ^:private inline-text-tags
  #{:em :strong :b :i :u :code :mark :small :sub :sup :abbr :cite :q :wbr})

(defn- extract-title-from-url
  "Extract a readable title from a URL path"
  [url]
  (when url
    (let [path (-> url
                   (string/replace #"^https?://[^/]+" "")
                   (string/replace #"^/" "")
                   (string/replace #"/$" ""))
          segments (string/split path #"/")
          last-segment (last segments)]
      (when (and last-segment (not= last-segment ""))
        (-> last-segment
            (string/replace #"-" " ")
            (string/replace #"_" " ")
            (string/replace #"\.(html?|php|asp|aspx|jsp|cgi|pl|py|rb|js|css|xml|json|txt|pdf|doc|docx|xls|xlsx|ppt|pptx|zip|tar|gz|rar|7z|mp3|mp4|avi|mov|wmv|flv|webm|ogg|wav|aac|flac|m4a|wma|ra|rm|rmvb|mkv|divx|xvid|3gp|3g2|amr|mid|midi|au|snd|aiff|aif|aifc|swf|fla|as|as3|mxml|swc|air|ipa|apk|deb|rpm|dmg|pkg|msi|exe|app|dll|so|dylib|a|lib|o|obj|class|jar|war|ear|sar|nar|kar|par|rar|zip|7z|tar|gz|bz2|xz|lzma|lz|lzo|lz4|zstd|lzop|lha|lzh|arc|arj|cab|msi|exe|com|bat|cmd|scr|pif|vbs|js|wsf|hta|chm|hlp|reg|inf|ini|cfg|conf|log|tmp|temp|bak|old|orig|save|swp|swo|swn)$" "")
            string/trim
            (as-> s (when-not (string/blank? s) s)))))))

(defn- direct-non-blank-text? [node]
  (some #(and (string? %) (not (string/blank? %))) (:content node)))

(defn- node-text
  "Extract text from a node, skipping non-title tags such as <time>."
  [node]
  (cond
    (string? node) node
    (and (map? node) (ignored-title-tags (:tag node))) ""
    (map? node)
    (let [children (:content node)]
      (if (some #(and (map? %) (not (inline-text-tags (:tag %)))) children)
        (string/join " " (map node-text children))
        (apply str (map node-text children))))
    :else ""))

(defn- collect-anchor-candidates
  "Collect candidate {:tag :text} blocks inside an anchor, skipping <time> and other ignored tags."
  [node]
  (cond
    (not (map? node)) []
    (ignored-title-tags (:tag node)) []
    :else
    (let [children (:content node)
          non-ignored-elements (->> children
                                    (filter map?)
                                    (remove #(ignored-title-tags (:tag %))))
          has-structural-children? (some #(not (inline-text-tags (:tag %))) non-ignored-elements)]
      (if (and has-structural-children? (not (direct-non-blank-text? node)))
        (mapcat collect-anchor-candidates non-ignored-elements)
        (let [txt (some-> (node-text node)
                          string/trim
                          (string/replace #"\s+" " "))]
          (if (string/blank? txt)
            []
            [{:tag (:tag node) :text txt}]))))))

(defn- text->words [s]
  (if (string? s)
    (->> (re-seq #"[\p{L}\p{N}]+" (string/lower-case s))
         (filter #(>= (count %) 2))
         set)
    #{}))

(defn- strip-description
  "Remove a duplicated trailing description from title when title is strictly longer
   and the description starts on a whitespace or separator boundary."
  [title description]
  (let [norm-desc (some-> description string/trim (string/replace #"\s+" " "))]
    (if (and (string? title)
             (string? norm-desc)
             (not (string/blank? norm-desc))
             (> (count title) (count norm-desc))
             (string/ends-with? title norm-desc))
      (let [prefix-end (- (count title) (count norm-desc))
            boundary-char (subs title (dec prefix-end) prefix-end)]
        (if (re-matches #"[\s–—:|·•]" boundary-char)
          (let [trimmed (-> (subs title 0 prefix-end)
                            (string/replace #"[\s\-–—:|·•]+$" "")
                            string/trim)]
            (if (string/blank? trimmed) title trimmed))
          title))
      title)))

(defn- pick-best-candidate [candidates link]
  (let [non-p (remove #(= :p (:tag %)) candidates)
        pool (if (seq non-p) non-p candidates)]
    (if (= 1 (count pool))
      (:text (first pool))
      (let [slug-words (text->words (extract-title-from-url link))
            scored (map-indexed (fn [idx c]
                                  (let [overlap (count (clojure.set/intersection slug-words
                                                                                 (text->words (:text c))))]
                                    (assoc c :idx idx :overlap overlap)))
                                pool)
            best-overlap (apply max (map :overlap scored))]
        (if (pos? best-overlap)
          (:text (first (filter #(= best-overlap (:overlap %)) scored)))
          (or (:text (first (filter #(> (count (string/split (:text %) #"\s+")) 1) pool)))
              (:text (first pool))))))))

(defn- find-heading
  "Look for the best cleaned heading (h1-h6) within node, preferring higher rank and URL slug match."
  [node link]
  (when node
    (let [candidates (->> (html/select node heading-selector)
                          (keep (fn [h]
                                  (when-let [cleaned (some-> h node-text clean-title)]
                                    {:tag (:tag h) :text cleaned}))))]
      (when (seq candidates)
        (let [best-rank (apply min (map #(heading-rank (:tag %)) candidates))
              top-headings (filter #(= best-rank (heading-rank (:tag %))) candidates)]
          (pick-best-candidate top-headings link))))))

(defn- clean-candidate-text [text description]
  (when-let [cleaned (-> text
                         (strip-description description)
                         clean-title)]
    (let [without-desc (strip-description cleaned description)]
      (if (= without-desc cleaned)
        cleaned
        (clean-title without-desc)))))

(defn- extract-anchor-title
  "Extract a clean title from an anchor's child elements, ignoring dates, <time>, and duplicated descriptions."
  [anchor link description]
  (when anchor
    (let [candidates (->> (collect-anchor-candidates anchor)
                          (keep (fn [{:keys [tag text]}]
                                  (when-let [cleaned (clean-candidate-text text description)]
                                    {:tag tag :text cleaned}))))]
      (when (seq candidates)
        (pick-best-candidate candidates link)))))

(defn extract-feed-information [post-node]
  (let [anchors (->> (html/select post-node [:a])
                     (remove #(> min-length-anchor-href (count (get-in % [:attrs :href] ""))))
                     (remove #(re-find common/ignore-href-pattern (get-in % [:attrs :href] ""))))
        main-anchor (if (= 1 (count anchors))
                      (first anchors)
                      (->> anchors
                           (remove #(map? (-> % :content first)))
                           (sort comp-content-length)
                           last))
        link (-> main-anchor :attrs :href)
        anchor-title (find-heading main-anchor link)
        nearby-title (find-heading post-node link)
        extra-content (search-for-extra-content post-node)
        description (:description extra-content)
        structured-anchor-title (extract-anchor-title main-anchor link (:description-candidate extra-content))
        url-title (extract-title-from-url link)
        final-title (or anchor-title
                        nearby-title
                        structured-anchor-title
                        (clean-title (:title extra-content))
                        url-title)]
    (when-not (string/blank? link)
      (when-not (pagination-link? link final-title)
        {:link link
         :title final-title
         :description description
         :published-date (when (:date extra-content)
                           (date/local-date->date (:date extra-content)))}))))

;; Minimum number of nodes that needs to contains feed-like information
(def min-node 2)

(defn- find-list*
  "Explore parent nodes to see if one is a list of content"
  [root-url content href]
  (if-let [loc (-> (hs/select-locs (hs/child (hs/and (hs/tag :a)
                                                     (hs/attr :href #(= (util/url->absolute-url root-url %)
                                                                        href))))
                                   content)
                   first)]
    (let [childs->entry (fn [maybe-childs]
                          (->> maybe-childs
                               (filter map?)
                               (map extract-feed-information)
                               (remove nil?)))
          results0 (-> loc
                       z/up
                       z/children
                       childs->entry)
          results1 (-> loc
                       z/up z/up
                       z/children
                       childs->entry)
          results2 (-> loc
                       z/up z/up z/up
                       z/children
                       childs->entry)
          results3 (-> loc
                       z/up z/up z/up z/up
                       z/children
                       childs->entry)
          results4 (-> loc
                       z/up z/up z/up z/up z/up
                       z/children
                       childs->entry)]
      (cond
        (< min-node (count results0)) results0
        (< min-node (count results1)) results1
        (< min-node (count results2)) results2
        (< min-node (count results3)) results3
        (< min-node (count results4)) results4
        :else nil))
    (throw (ex-info "The href cannot be found in the document"
                    {:href href
                     :root-url root-url}))))

;; TODO Once found the content should be update to not have to parse the entire structure again
;; find-list* should return the modify content as well
(defn- find-list [source-url content hrefs]
  (loop [href-set (set hrefs)
         explored #{}
         results []]
    (cond
      (empty? href-set)
      (->> results
           (group-by :link)
           vals
           (map first))
      (get explored (first href-set))
      (recur (disj href-set (first href-set)) explored results)

      :else (let [founds (->> (find-list* source-url content (first href-set))
                              (filter #(get href-set (:link %))))
                  href-found-set (set (map :link founds))]
              (if (empty? founds)
                (recur (disj href-set (first href-set))
                       (conj explored (first href-set))
                       results)
                (recur (clojure.set/difference href-set href-found-set)
                       (conj explored (first href-set))
                       (concat results founds)))))))

(defn poor-man-rss-html
  ([url] (poor-man-rss-html url nil))
  ([url opts]
   (let [content (rss.html/fetch-hickory url {"User-Agent" "super-rss poor-man-rss"} opts)
         root-url (common/get-root-url url)
         all-links (->> (find-all-links root-url content)
                        (remove #(= url %)))]
     (find-list root-url content all-links))))
