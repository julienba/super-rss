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

(def ^:private cta-trailing
  "(?:\\s*+(?:→|»|>{1,2}|\\.{3}|…))?")

(def ^:private standalone-cta-re
  (re-pattern (str "(?i)^" cta-phrases cta-trailing "$")))

(def ^:private separated-cta-re
  (re-pattern (str "(?i)(?<![\\s\\-–—|·•→])\\s*+[-–—|·•→]++\\s*+" cta-phrases cta-trailing "$")))

(def ^:private punctuated-cta-re
  (re-pattern (str "(?i)(?<=[.!?])\\s++" cta-phrases cta-trailing "$")))

(def ^:private capitalized-cta-re
  (re-pattern (str "(?<!\\s)\\s++(?:Read [Mm]ore|READ MORE|Continue [Rr]eading|CONTINUE READING|Learn [Mm]ore|LEARN MORE)" cta-trailing "$")))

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
          ;; Remove common blog navigation patterns (only at the end)
          (string/replace #"\s*[-–]\s*Blog\s*$" "")
          (string/replace #"\s*[-–]\s*News\s*$" "")
          (string/replace #"\s*[-–]\s*Articles\s*$" "")
          (string/replace #"\s*[-–]\s*Insights\s*$" "")
          ;; Remove common navigation text before edge-date stripping so dates before a CTA are exposed
          strip-cta-suffix
          ;; Remove leading/trailing dates (and optional trailing author after a date)
          date/strip-edge-dates
          ;; Strip CTA again in case edge-date removal exposed a trailing/standalone CTA
          strip-cta-suffix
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
                   (string/replace #"(?s)[?#].*$" "")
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
    (let [children (remove #(and (map? %) (ignored-title-tags (:tag %)))
                           (:content node))]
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
    (= :p (:tag node))
    (let [txt (some-> (node-text node)
                      string/trim
                      (string/replace #"\s+" " "))]
      (if (string/blank? txt)
        []
        [{:tag :p :text txt}]))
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

(defn- collect-sibling-descriptions
  "Collect whitespace-normalized <p> text blocks in post-node outside main-anchor."
  [node anchor]
  (cond
    (not (map? node)) []
    (= node anchor) []
    (ignored-title-tags (:tag node)) []
    (= :p (:tag node))
    (let [txt (some-> (node-text node)
                      string/trim
                      (string/replace #"\s+" " "))]
      (if (and (not (string/blank? txt))
               (< min-length-anchor-content (count txt)))
        [txt]
        []))
    :else
    (mapcat #(collect-sibling-descriptions % anchor) (:content node))))

(defn- text->words [s]
  (if (string? s)
    (->> (re-seq #"[\p{L}\p{N}]+" (string/lower-case s))
         (filter #(>= (count %) 2))
         set)
    #{}))

(def ^:private trailing-separator-chars
  #{\- \– \— \: \| \· \•})

(defn- trim-trailing-separators [^String s]
  (loop [i (count s)]
    (if (pos? i)
      (let [ch (.charAt s (dec i))]
        (if (or (Character/isWhitespace ch)
                (trailing-separator-chars ch))
          (recur (dec i))
          (subs s 0 i)))
      "")))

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
                            trim-trailing-separators
                            string/trim)]
            (if (string/blank? trimmed) title trimmed))
          title))
      title)))

(defn- strip-descriptions [title descriptions]
  (reduce strip-description title (sort-by (comp - count) descriptions)))

(defn- jaccard-similarity [words-a words-b]
  (let [union-size (count (clojure.set/union words-a words-b))]
    (if (pos? union-size)
      (/ (count (clojure.set/intersection words-a words-b))
         union-size)
      0)))

(defn- word-count [s]
  (count (string/split (string/trim s) #"\s+")))

(defn- split-span-title
  "If all candidates are sibling :span elements and each contributes unique slug words,
   rejoin them as a single split title."
  [pool slug-words]
  (when (and (> (count pool) 1)
             (seq slug-words)
             (every? #(= :span (:tag %)) pool))
    (let [matched-sets (mapv #(clojure.set/intersection slug-words (text->words (:text %))) pool)]
      (when (every? (fn [idx]
                      (let [mine (nth matched-sets idx)
                            others (apply clojure.set/union
                                          (keep-indexed #(when (not= %1 idx) %2) matched-sets))]
                        (seq (clojure.set/difference mine others))))
                    (range (count pool)))
        (clean-title (string/join " " (map :text pool)))))))

(defn- candidate-rank-key [slug-words idx {:keys [text]}]
  (let [words (text->words text)
        overlap (count (clojure.set/intersection slug-words words))
        wc (word-count text)
        jaccard (jaccard-similarity slug-words words)]
    [(pos? overlap)
     (> wc 1)
     (<= wc 15)
     overlap
     jaccard
     (- idx)]))

(defn- heading-rank-key [slug-words idx {:keys [tag text]}]
  (let [words (text->words text)
        overlap (count (clojure.set/intersection slug-words words))
        wc (word-count text)
        jaccard (jaccard-similarity slug-words words)]
    [(pos? overlap)
     (and (pos? overlap) (> wc 1))
     overlap
     (- (heading-rank tag))
     (> wc 1)
     jaccard
     (- idx)]))

(defn- pick-best-candidate [candidates link]
  (let [non-p (remove #(= :p (:tag %)) candidates)
        pool (if (seq non-p) non-p candidates)]
    (if (= 1 (count pool))
      (:text (first pool))
      (let [slug-words (text->words (extract-title-from-url link))]
        (or (split-span-title pool slug-words)
            (->> pool
                 (map-indexed (fn [idx c] {:key (candidate-rank-key slug-words idx c)
                                           :text (:text c)}))
                 (sort-by :key #(compare %2 %1))
                 first
                 :text))))))

(defn- find-heading
  "Look for the best cleaned heading (h1-h6) within node, preferring URL slug coverage, multi-word headings, and higher heading rank."
  [node link]
  (when node
    (let [candidates (->> (html/select node heading-selector)
                          (keep (fn [h]
                                  (when-let [cleaned (some-> h node-text clean-title)]
                                    {:tag (:tag h) :text cleaned}))))]
      (when (seq candidates)
        (if (= 1 (count candidates))
          (:text (first candidates))
          (let [slug-words (text->words (extract-title-from-url link))]
            (->> candidates
                 (map-indexed (fn [idx c] {:key (heading-rank-key slug-words idx c)
                                           :text (:text c)}))
                 (sort-by :key #(compare %2 %1))
                 first
                 :text)))))))

(defn- clean-candidate-text [text descriptions]
  (when-let [cleaned (-> text
                         (strip-descriptions descriptions)
                         clean-title)]
    (let [without-desc (strip-descriptions cleaned descriptions)]
      (if (= without-desc cleaned)
        cleaned
        (clean-title without-desc)))))

(defn- extract-anchor-title
  "Extract a clean title from an anchor's child elements, ignoring dates, <time>, and duplicated descriptions."
  [anchor link descriptions]
  (when anchor
    (let [candidates (->> (collect-anchor-candidates anchor)
                          (keep (fn [{:keys [tag text]}]
                                  (when-let [cleaned (clean-candidate-text text descriptions)]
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
        extra-content (search-for-extra-content post-node)
        description (:description extra-content)
        sibling-descriptions (collect-sibling-descriptions post-node main-anchor)
        final-title (or (find-heading main-anchor link)
                        (extract-anchor-title main-anchor link sibling-descriptions)
                        (find-heading post-node link)
                        (clean-title (:title extra-content))
                        (extract-title-from-url link))]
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
