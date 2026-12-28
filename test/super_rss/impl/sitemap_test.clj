(ns super-rss.impl.sitemap-test
  (:require [clojure.instant :as instant]
            [clojure.string :as string]
            [clojure.test :refer [are deftest is testing]]
            [super-rss.core :as core]
            [super-rss.impl.sitemap :as sut]
            [super-rss.test-site :as site]))

(deftest test-url->title
  (testing "Extract title from URL with hyphens"
    (is (= "Ohpen And Ortec Finance Join Forces To Bring Innovation To Pensions"
           (#'sut/url->title "https://www.ohpen.com/latest-insights/article/ohpen-and-ortec-finance-join-forces-to-bring-innovation-to-pensions"))))

  (testing "Extract title from URL with trailing slash"
    (is (= "Investment Products"
           (#'sut/url->title "https://www.ohpen.com/our-platform/module/investment-products/"))))

  (testing "Extract title from URL with query parameters"
    (is (= "My Article"
           (#'sut/url->title "https://example.com/blog/my-article?utm_source=twitter&id=123"))))

  (testing "Extract title from URL with fragment"
    (is (= "About Us"
           (#'sut/url->title "https://example.com/about-us#team"))))

  (testing "Extract title from URL with .html extension"
    (is (= "Contact"
           (#'sut/url->title "https://example.com/contact.html"))))

  (testing "Extract title from URL with .htm extension"
    (is (= "Index"
           (#'sut/url->title "https://example.com/index.htm"))))

  (testing "Extract title from URL with other extensions"
    (is (= "Document"
           (#'sut/url->title "https://example.com/document.php"))))

  (testing "Extract title from URL with underscores"
    (is (= "My Great Article"
           (#'sut/url->title "https://example.com/my_great_article"))))

  (testing "Extract title from URL with mixed separators"
    (is (= "Some Long Title Here"
           (#'sut/url->title "https://example.com/some-long_title-here"))))

  (testing "Extract title from URL with numbers"
    (is (= "Article 123 Title"
           (#'sut/url->title "https://example.com/article-123-title"))))

  (testing "Extract title from short path"
    (is (= "Leaseplan"
           (#'sut/url->title "https://www.ohpen.com/clients-and-cases/cases/leaseplan"))))

  (testing "Extract title from root URL"
    (is (nil? (#'sut/url->title "https://www.ohpen.com/"))))

  (testing "Extract title from root URL without trailing slash"
    (is (nil? (#'sut/url->title "https://www.ohpen.com"))))

  (testing "Handle nil URL"
    (is (nil? (#'sut/url->title nil))))

  (testing "Handle empty URL"
    (is (nil? (#'sut/url->title ""))))

  (testing "Handle URL with only query params"
    (is (nil? (#'sut/url->title "https://example.com/?page=1"))))

  (testing "Handle URL with special characters in path"
    (is (= "Hello World"
           (#'sut/url->title "https://example.com/hello-world"))))

  (testing "Handle URL with multiple consecutive hyphens"
    (is (= "Multiple Spaces Test"
           (#'sut/url->title "https://example.com/multiple---spaces--test"))))

  (testing "Handle URL with single character segments"
    (is (= "A"
           (#'sut/url->title "https://example.com/path/to/a")))))

(deftest test-cleanup-titles
  (testing "When all titles are nil, generate from URLs"
    (let [input [{:title nil :link "https://example.com/article-one"}
                 {:title nil :link "https://example.com/article-two"}
                 {:title nil :link "https://example.com/article-three"}]
          result (#'sut/cleanup-titles input)]
      (is (= "Article One" (:title (first result))))
      (is (= "Article Two" (:title (second result))))
      (is (= "Article Three" (:title (nth result 2))))))

  (testing "When all titles are the same, generate from URLs"
    (let [input [{:title "Same Title" :link "https://example.com/article-one"}
                 {:title "Same Title" :link "https://example.com/article-two"}
                 {:title "Same Title" :link "https://example.com/article-three"}]
          result (#'sut/cleanup-titles input)]
      (is (= "Article One" (:title (first result))))
      (is (= "Article Two" (:title (second result))))
      (is (= "Article Three" (:title (nth result 2))))))

  (testing "When titles are different, keep original titles"
    (let [input [{:title "First Article" :link "https://example.com/article-one"}
                 {:title "Second Article" :link "https://example.com/article-two"}
                 {:title "Third Article" :link "https://example.com/article-three"}]
          result (#'sut/cleanup-titles input)]
      (is (= "First Article" (:title (first result))))
      (is (= "Second Article" (:title (second result))))
      (is (= "Third Article" (:title (nth result 2))))))

  (testing "Handle empty input"
    (is (nil? (#'sut/cleanup-titles []))))

  (testing "Handle nil input"
    (is (nil? (#'sut/cleanup-titles nil))))

  (testing "Handle single item with nil title"
    (let [input [{:title nil :link "https://example.com/single-article"}]
          result (#'sut/cleanup-titles input)]
      (is (= "Single Article" (:title (first result))))))

  (testing "Handle URL that cannot generate title (root URL)"
    (let [input [{:title nil :link "https://example.com/"}
                 {:title nil :link "https://example.com/article"}]
          result (#'sut/cleanup-titles input)]
      (is (nil? (:title (first result))))
      (is (= "Article" (:title (second result))))))

  (testing "Preserve other fields while updating title"
    (let [input [{:title nil
                  :link "https://example.com/my-article"
                  :description "Some description"
                  :published-date "2025-01-01"}]
          result (#'sut/cleanup-titles input)]
      (is (= "My Article" (:title (first result))))
      (is (= "Some description" (:description (first result))))
      (is (= "2025-01-01" (:published-date (first result))))))

  (testing "Real world example from ohpen.com sitemap"
    (let [input [{:title "Latest Insights"
                  :link "https://www.ohpen.com/latest-insights/article/ohpen-and-ortec-finance-join-forces-to-bring-innovation-to-pensions"}
                 {:title "Latest Insights"
                  :link "https://www.ohpen.com/latest-insights/article/aegon-chooses-ohpen-platform-to-modernise-savings-and-investment-administration"}
                 {:title "Latest Insights"
                  :link "https://www.ohpen.com/latest-insights/article/fintech-company-ohpen-enters-pension-market-through-partnership-with-tkp"}]
          result (#'sut/cleanup-titles input)]
      (is (= "Ohpen And Ortec Finance Join Forces To Bring Innovation To Pensions" (:title (first result))))
      (is (= "Aegon Chooses Ohpen Platform To Modernise Savings And Investment Administration" (:title (second result))))
      (is (= "Fintech Company Ohpen Enters Pension Market Through Partnership With Tkp" (:title (nth result 2)))))))

(deftest test-find-sitemap-url-in-robots
  (testing "Single sitemap in robots.txt with Sitemap key"
    (is (= "https://example.com/sitemap.xml"
           (#'sut/find-sitemap-url-in-robots-contents "https://example.com"
                                                      [{:key "User-agent" :value "*"}
                                                       {:key "Sitemap" :value "https://example.com/sitemap.xml"}]))))

  (testing "Single sitemap in robots.txt with lowercase sitemap key"
    (is (= "https://example.com/sitemap.xml"
           (#'sut/find-sitemap-url-in-robots-contents "https://example.com"
                                                      [{:key "User-agent" :value "*"}
                                                       {:key "sitemap" :value "https://example.com/sitemap.xml"}]))))

  (testing "Multiple sitemaps - returns first when no article prefix match"
    (is (= "https://example.com/sitemap.xml"
           (#'sut/find-sitemap-url-in-robots-contents "https://example.com"
                                                      [{:key "User-agent" :value "*"}
                                                       {:key "sitemap" :value "https://example.com/sitemap.xml"}
                                                       {:key "sitemap" :value "https://example.com/other-sitemap.xml"}
                                                       {:key "sitemap" :value "https://example.com/third-sitemap.xml"}]))))

  (testing "Multiple sitemaps with article prefix match - real world rasa.com case"
    (is "https://rasa.com/blog/sitemap.xml"
        (#'sut/find-sitemap-url-in-robots-contents "https://rasa.com"
                                                   [{:key "User-agent" :value "*"}
                                                    {:key "sitemap" :value "https://rasa.com/sitemap.xml"}
                                                    {:key "sitemap" :value "https://rasa.com/blog/sitemap.xml"}
                                                    {:key "sitemap" :value "https://rasa.com/summit/sitemap.xml"}
                                                    {:key "sitemap" :value "https://rasa.com/docs/rasa/sitemap.xml"}
                                                    {:key "sitemap" :value "https://rasa.com/docs/rasa-x/sitemap.xml"}
                                                    {:key "sitemap" :value "https://rasa.community/sitemap.xml"}])))

  (testing "No sitemap in robots.txt - returns empty sequence or nil"
    (is (nil? (#'sut/find-sitemap-url-in-robots-contents "https://example.com"
                                                         [{:key "User-agent" :value "*"}
                                                          {:key "Disallow" :value "/admin/"}]))))
  (testing "robots.txt can have comment"
    (is (= "https://dust.tt/sitemap.xml"
           (#'sut/find-sitemap-url-in-robots-contents "https://dust.tt"
                                                      [{:key "# *", :value nil}
                                                       {:key "User-agent", :value "*"}
                                                       {:key "Allow", :value "/"}
                                                       {:key "Disallow", :value "/api*"}
                                                       {:key "Disallow", :value "/w*"}
                                                       {:key "Disallow", :value "/poke*"}
                                                       {:key "Disallow", :value "/oauth*"}
                                                       {:key "Disallow", :value "/sso-enforced"}
                                                       {:key "Disallow", :value "/no-workspace"}
                                                       {:key "Disallow", :value "/maintenance"}
                                                       {:key "Disallow", :value "/login-error"}
                                                       {:key "# Host", :value nil}
                                                       {:key "Host", :value "https://dust.tt"}
                                                       {:key "# Sitemaps", :value nil}
                                                       {:key "Sitemap", :value "https://dust.tt/sitemap.xml"}])))))

(def ^:private wp-rocket-html
  "<!doctype html><html><head>
   <link rel=\"preload\" href=\"/style.css\" data-rocket-prefetch as=\"style\">
   </head><body><h1>Page not found</h1></body></html>")

(def ^:private bare-ampersand-html
  "<!doctype html><html><body><p>Tips & tricks</p></body></html>")

(def ^:private valid-sitemap
  "<?xml version=\"1.0\" encoding=\"UTF-8\"?>
   <urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">
     <url><loc>https://example.com/blog/first</loc><lastmod>2026-01-02</lastmod></url>
     <url><loc>https://example.com/blog/second</loc><lastmod>2026-03-04</lastmod></url>
   </urlset>")

(defn- fetch-sitemap [page]
  (site/with-site {"/sitemap.xml" page}
    (fn [_] (#'sut/fetch-sitemap (str site/url "/sitemap.xml") {}))))

(deftest fetch-sitemap-non-xml-test
  (testing "HTML served at a sitemap path yields nothing instead of throwing"
    (are [body description] (nil? (fetch-sitemap body))
      wp-rocket-html "WP Rocket page with an unquoted data-rocket-prefetch attribute"
      bare-ampersand-html "HTML page containing a bare &"
      "<!doctype html><html><head><meta charset=\"utf-8\"></head></html>" "HTML with an unterminated <meta>"
      "" "empty body"
      "Not found" "plain text soft-404"))

  (testing "a body that opens like XML but is malformed yields nothing instead of throwing"
    (is (nil? (fetch-sitemap "<?xml version=\"1.0\"?><urlset><url><loc>oops"))))

  (testing "a well-formed sitemap still parses, newest first"
    (let [result (fetch-sitemap valid-sitemap)]
      (is (= ["https://example.com/blog/second" "https://example.com/blog/first"]
             (map :url result)))
      (is (= (instant/read-instant-date "2026-03-04") (:lastmod (first result))))))

  (testing "a non-200 yields nothing"
    (is (nil? (fetch-sitemap [404 valid-sitemap])))))

(deftest find-sitemap-url-fallback-test
  (testing "/sitemap.xml is only accepted when its body is XML"
    (are [body sitemap-url] (= sitemap-url
                               (site/with-site {"/" "<html></html>" "/sitemap.xml" body}
                                 (fn [_] (#'sut/find-sitemap-url site/url {}))))
      wp-rocket-html nil
      valid-sitemap "https://example.com/sitemap.xml")))

(deftest fetch-sitemap-loc-less-entry-test
  (testing "a <url> with no <loc> is dropped rather than left to NPE downstream"
    (let [body (str "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                    "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">"
                    "  <url><lastmod>2026-01-02</lastmod></url>"
                    "  <url><loc>https://example.com/blog/first</loc></url>"
                    "</urlset>")
          result (fetch-sitemap body)]
      (is (= ["https://example.com/blog/first"] (map :url result)))))

  (testing "the sitemap index walk survives a loc-less entry"
    (let [index (str "<?xml version=\"1.0\"?><sitemapindex>"
                     "<sitemap><lastmod>2026-01-02</lastmod></sitemap>"
                     "</sitemapindex>")]
      (is (empty? (site/with-site {"/sitemap.xml" index}
                    (fn [_] (doall (#'sut/sitemap-url->sitemap-contents "https://example.com/sitemap.xml" {})))))))))

(deftest body-looks-like-xml?-test
  (testing "accepted openings"
    (are [body description] (#'sut/body-looks-like-xml? body)
      "<?xml version=\"1.0\"?><urlset/>" "XML declaration"
      "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\"></urlset>" "bare urlset root"
      "<sitemapindex></sitemapindex>" "bare sitemapindex root"
      (str "\uFEFF" "<?xml version=\"1.0\"?><urlset/>") "body prefixed with a BOM"
      "\n  <?xml version=\"1.0\"?><urlset/>" "leading whitespace"
      "<?XML version=\"1.0\"?><URLSET/>" "uppercase"))

  (testing "rejected openings"
    (are [body description] (nil? (#'sut/body-looks-like-xml? body))
      "<!doctype html><html></html>" "HTML page"
      "<html><body><urlset/></body></html>" "XML-looking element further down an HTML page"
      "Not found" "plain text"
      "" "empty body"
      nil "nil body")))

(def ^:private article-page
  "<html><head><title>An article | Site</title><meta name=\"description\" content=\"About it\"></head></html>")

(defn- sitemap-of
  "A sitemap listing `paths`, newest first."
  [paths]
  (str "<?xml version=\"1.0\"?><urlset>"
       (string/join (map-indexed (fn [i path]
                                   (format "<url><loc>%s%s</loc><lastmod>2026-05-%02d</lastmod></url>" site/url path (- 28 i)))
                                 paths))
       "</urlset>"))

(defn- get-feed
  "Run :sitemap on `path`, raising its failure."
  [path]
  (core/get-feed (str site/url path) {:method :sitemap :throw? true} {}))

(defn- raised-error [f]
  (try (f) :nothing-raised (catch Exception e (:super-rss/error (ex-data e)))))

(defn- crawl
  "Run :sitemap on a site listing the articles `path->page`, in that order.
   Returns the entries, links reduced to their path, and the articles requested."
  [& path->page]
  (let [listed (map vec (partition 2 path->page))]
    (site/with-site (into {"/" "<html></html>" "/sitemap.xml" (sitemap-of (map first listed))} listed)
      (fn [requests]
        (let [entries (mapv #(update % :link string/replace site/url "") (:results (get-feed "")))]
          {:entries entries
           :requests (filterv (set (map first listed)) @requests)})))))

(deftest only-articles-are-crawled-test
  (testing "section roots, pagination and other pages of a sitemap are not requested"
    (let [articles ["/insights/ai-powered-presentations" "/insights/future-of-work" "/insights/productivity-tips"]
          ; Listed first, so that the crawl limit is not what leaves them out
          others ["/insights/" "/insights/2" "/about" "/contact" "/docs/blog/setup"]]
      (is (= articles
             (:requests (apply crawl (interleave (concat others articles) (repeat article-page)))))))))

(deftest unreadable-site-parts-test
  (let [sitemap (sitemap-of ["/blog/gone" "/blog/article"])
        site {"/" "<html></html>" "/sitemap.xml" sitemap "/blog/article" article-page}
        links (fn [site] (site/with-site site (fn [_] (mapv :link (:results (get-feed ""))))))]
    (testing "what cannot be read does not hide the article that can"
      (are [description pages] (= ["https://example.com/blog/article"] (links (merge site pages)))
        "an article is gone" {}
        "challenged homepage" {"/" site/challenge}
        "homepage without an answer" {"/" site/hang-up}
        "robots.txt without an answer" {"/robots.txt" site/hang-up}))))

(deftest no-sitemap-test
  (testing "a homepage that was not the url asked for is not the reason a feed is missing"
    (doseq [homepage [[404 "gone"] site/challenge site/hang-up]]
      (site/with-site {"/" homepage "/blog" "<html><body><p>Nothing yet</p></body></html>"}
        (fn [requests]
          (is (nil? (get-feed "/blog")))
          (is (= ["/robots.txt" "/" "/sitemap.xml"] @requests))
          (is (nil? (core/get-feed (str site/url "/blog") {:throw? true} {})))))))

  (testing "without any sitemap the homepage's failure is raised"
    (site/with-site {"/" site/challenge}
      (fn [requests]
        (is (= :challenge (raised-error #(get-feed ""))))
        (is (= ["/robots.txt" "/" "/sitemap.xml"] @requests))
        (is (= :challenge (raised-error #(get-feed "/")))))))

  (testing "no sitemap on a healthy site is not a failure"
    (site/with-site {"/" "<html></html>"}
      (fn [_] (is (nil? (get-feed "")))))))

(deftest unreadable-article-test
  (testing "an article that exists but cannot be read is kept, titled after its URL"
    (doseq [page [site/challenge [403 "Forbidden"] [429 "Slow down"] [500 "Oops"] [503 "Later"]]]
      (testing page
        (is (= [{:title "First Post" :description nil :link "/blog/first-post" :published-date #inst "2026-05-28"}
                {:title "An article" :description "About it" :link "/blog/second-post" :published-date #inst "2026-05-27"}]
               (:entries (crawl "/blog/first-post" page
                                "/blog/second-post" article-page)))))))
  (testing "an article that is gone, or does not answer, is left out"
    (doseq [page [[404 "Not found"] [410 "Gone"] site/hang-up]]
      (testing page
        (is (= ["/blog/second-post"]
               (map :link (:entries (crawl "/blog/first-post" page
                                           "/blog/second-post" article-page)))))))))

(deftest crawl-limit-test
  (let [paths (fn [prefix n] (map #(str "/blog/" prefix "-" %) (range n)))
        pages (fn [paths page] (interleave paths (repeat page)))
        live (paths "live" 40)]
    (testing "a healthy sitemap costs 3 article requests"
      (let [{:keys [entries requests]} (apply crawl (pages live article-page))]
        (is (= (take 3 live) (map :link entries)))
        (is (= ["Live 0" "Live 1" "Live 2"] (map :title entries))
            "articles that all have the same title are titled after their URL")
        (is (= (take 3 live) requests))))
    (testing "dead articles do not hide the ones behind them"
      (let [dead (paths "dead" 5)
            {:keys [entries requests]} (apply crawl (concat (pages dead [404 "Not found"])
                                                            (pages live article-page)))]
        (is (= (take 3 live) (map :link entries)))
        (is (= (concat dead (take 3 live)) requests))))
    (testing "a sitemap of dead articles is given up on after 10"
      (let [dead (paths "dead" 20)
            {:keys [entries requests]} (apply crawl (pages dead [404 "Not found"]))]
        (is (empty? entries))
        (is (= (take 10 dead) requests))))))
