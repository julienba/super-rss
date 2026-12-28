(ns super-rss.impl.common
  (:require [clojure.string :as string]))

(def ignore-href-pattern
  (re-pattern "(?i)#|instagram|facebook|twitter|linkedin|/terms-and-privacy/|^/author|^/privacypolicy/|privacypolicy.html|^mailto:|^javascript:"))

(def ^:private post-prefix #{"/post/"
                             "/blog/"
                             "/content/"
                             "/news/"
                             "/article/"
                             "/articles/"
                             "/library/"
                             "/insights/"})

(defn ^:deprecated blog-url?
  "Attempt to detect URL that look like a blog post with content (ie. no category, no wrongly name page that ends in the sitemap by mistake)"
  [url]
  (and (some #(when (string/includes? url %)
                %)
             post-prefix)
       (not (string/includes? url "/category/"))
       (not (string/includes? url "/author/"))
       (not (string/includes? url "/tag/"))
       (not (string/includes? url "/tags/"))
       (not (string/ends-with? url "/blog/"))
       (not (string/ends-with? url "/news/"))
       (not (string/ends-with? url "/insights/"))
       (boolean (seq (re-find #"[a-zA-Z]+" (last (string/split url #"/")))))))

(def ^:deprecated article-prefix
  #"(?i)#|^/blog/|^blog/|^/news/|^news/|^/articles/|^articles/|^/insights|^insights|^/library/|^library/")

(def pagination-url-pattern
  "Matches `/blog/2`, `/page/3/`, `/page-2.html`, `?page=2`, and date archives such as `/blog/2024/05/`.
   The number has to end the path: `/blog/2024/05/my-post` and `/blog/10-tips` are articles."
  (re-pattern (str "(?i)/(page|p|posts|articles|blog|news|insights)/\\d[\\d/]*(\\?.*)?$"
                   ; A file is pagination only here, `/articles/12345.html` is an article
                   "|/(page|p)[/-]\\d+(/index)?(\\.\\w+)?/?(\\?.*)?$"
                   "|\\?page=\\d+"
                   ; Outside of the sections above, `/story/12345/` is more likely an article
                   "|/\\d+$")))

(defn- remove-pagination [urls]
  (remove #(re-find pagination-url-pattern %) urls))

(defn- path
  "The url without its host, which can look like a section: https://news.example.com"
  [url]
  (string/replace-first url #"^https?://[^/]+" ""))

(defn- in-section?
  "Is this page under `/blog/`, `/news` and the like?"
  [url]
  (re-find #"/blog/..*|/article/..*|/post..*|/news..*|/insights/..*" (path url)))

(defn- filed-by-date?
  "`/2026/my-post`, `/2026-12-08/my-post`, but not the archive `/2026/12/`"
  [url]
  (re-find #"/(19|20)\d\d[/-][^?]*[a-zA-Z]" (path url)))

(defn cleanup-urls
  "Cleanup urls that are not intresting and not from the same domain.
   URLs are expected to be absolutes"
  [root-url urls]
  (let [filter-urls (->> urls
                         (remove string/blank?)
                         (remove #(= root-url %))
                         (remove #(= (str root-url "/") %))
                         (filter #(string/starts-with? % root-url))
                         (remove #(re-find #"(?i)#|/author/|/terms-and-privacy/|/article$|/articles$|/blog$|/blog/$|/contact$|/contact/$|/news$|/news/$|/insights$|/insights/$|/tag$|/tag/$|/about$|/about-us$|/about-us/$|/privacypolicy|/terms-and-privacy/|javascript:|mailto:|all-posts$|all-posts/$|privacy-policy$"
                                           %))
                         distinct)
        section-urls (filter in-section? filter-urls)]
    ; Pagination is not an article, but it tells that a site has a blog
    (or (when (<= 3 (count section-urls))
          ; The section can be a minor one, next to articles filed by date
          (seq (remove-pagination (filter (some-fn in-section? filed-by-date?) filter-urls))))
        (remove-pagination filter-urls))))
