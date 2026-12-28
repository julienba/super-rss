(ns super-rss.impl.common-test
  (:require [clojure.string :as string]
            [clojure.test :refer [deftest is testing]]
            [super-rss.impl.common :as sut]))

(deftest cleanup-urls-test
  (is (empty? (sut/cleanup-urls "http://a.com/" ["/"]))
      "Not interested in the root url")
  (is (not= ["https://b.com/another"] (sut/cleanup-urls "http://a.com/" ["https://b.com/another"]))
      "Keep external link")
  (is (= ["http://a.com/blog/article0"
          "http://a.com/blog/article1"
          "http://a.com/blog/article2"]
         (sort (sut/cleanup-urls "http://a.com/" ["http://a.com/blog"
                                                  "http://a.com/blog/"
                                                  "http://a.com/random"
                                                  "http://a.com/random/more"
                                                  "http://a.com/blog/article0"
                                                  "http://a.com/blog/article1"
                                                  "http://a.com/blog/article2"])))
      "Keep links with blog if more than 2")
  (is (= ["http://a.com/random"
          "http://a.com/blog/article1"]
         (sut/cleanup-urls "http://a.com/" ["http://a.com/random"
                                            "http://a.com/blog/article1"]))
      "Not enough URLs with blog")
  (is (= ["http://a.com/insights/article0"
          "http://a.com/insights/article1"
          "http://a.com/insights/article2"]
         (sort (sut/cleanup-urls "http://a.com/" ["http://a.com/insights"
                                                  "http://a.com/insights/"
                                                  "http://a.com/random"
                                                  "http://a.com/random/more"
                                                  "http://a.com/insights/article0"
                                                  "http://a.com/insights/article1"
                                                  "http://a.com/insights/article2"])))
      "Keep links with insights if more than 2")
  (is (empty? (sut/cleanup-urls "http://a.com/" ["http://a.com/insights"
                                                 "http://a.com/insights/"]))
      "Filter out insights root URLs")
  (is (empty? (sut/cleanup-urls "http://a.com/" ["http://a.com/insights/2"
                                                 "http://a.com/insights/3"]))
      "Filter out insights pagination URLs"))

;; Shared with `smart-links/pagination-link?`, which filters on the same pattern
(def pagination-urls
  ["http://a.com/blog/2"
   "http://a.com/blog/2/"
   "http://a.com/blog/2?sort=asc"
   "http://a.com/news/2"
   "http://a.com/insights/2"
   "http://a.com/articles/2"
   "http://a.com/posts/2"
   "http://a.com/p/2"
   "http://a.com/page/3/"
   "http://a.com/blog/page/3/?sort=asc"
   "http://a.com/BLOG/Page/3"
   "http://a.com/page-2"
   "http://a.com/page-2/"
   "http://a.com/p-2"
   "http://a.com/blog?page=2"
   "http://a.com/blog/?page=2&sort=asc"
   "http://a.com/2"
   "http://a.com/blog/page/2.html"
   "http://a.com/blog/page/3/index.html"
   "http://a.com/page-2.html"
   ; Archives by date list articles, they are not one
   "http://a.com/blog/2024"
   "http://a.com/blog/2024/05/"
   "http://a.com/blog/2024/05/17"])

(def article-urls
  ["http://a.com/blog/2024/05/my-post"
   "http://a.com/blog/2024/05/17/my-post/"
   "http://a.com/blog/10-tips-for-x"
   "http://a.com/news/2024-in-review"
   "http://a.com/articles/12345/my-post"
   "http://a.com/posts/3d-printing"
   "http://a.com/p/5-ideas"
   "http://a.com/page-2-of-my-life"
   "http://a.com/blog/top-10"
   "http://a.com/story/12345/"
   "http://a.com/articles/12345.html"])

(deftest pagination-url-test
  (testing "pagination and archives are left out"
    (doseq [url pagination-urls]
      (is (empty? (sut/cleanup-urls "http://a.com/" [url])) url)))
  (testing "a number elsewhere in the URL of an article is fine"
    (doseq [url article-urls]
      (is (= [url] (sut/cleanup-urls "http://a.com/" [url])) url)))
  (testing "a very long numeric path is matched without overflowing the stack"
    (let [url (str "http://a.com/blog" (string/join (repeat 20000 "/1")))]
      (is (empty? (sut/cleanup-urls "http://a.com/" [url])))
      (is (= [(str url "/post")] (sut/cleanup-urls "http://a.com/" [(str url "/post")]))))))

(deftest cleanup-urls-with-pagination-test
  (let [cleanup (fn [& paths]
                  (->> (map #(str "http://a.com" %) paths)
                       (sut/cleanup-urls "http://a.com/")
                       (map #(subs % (count "http://a.com")))))]
    (testing "pagination tells that a small blog is one"
      (doseq [page ["/blog/?page=2" "/blog/page-2" "/blog/page/2"]]
        (is (= ["/blog/one-post" "/blog/two-post"]
               (cleanup "/blog/one-post" "/blog/two-post" page "/pricing-plans" "/our-customers"))
            page)))
    (testing "pagination alone does not hide the articles living elsewhere"
      (is (= ["/one-post" "/two-post"]
             (cleanup "/one-post" "/two-post" "/blog/2" "/blog/3" "/blog?page=4" "/blog/page-5"))))))

(deftest cleanup-urls-hostname-test
  (testing "a hostname that reads like a section does not make every page of the site an article"
    (doseq [host ["http://a.com" "http://news.a.com" "http://newsletter.io" "http://posthog.com" "http://post.a.com:8080" "http://2026-conf.com"]]
      (let [urls (fn [& paths] (map #(str host %) paths))
            articles (urls "/blog/first" "/news/second" "/posts/third")
            others (urls "/pricing-plans" "/our-customers")]
        (is (= articles (sut/cleanup-urls (str host "/") (concat others articles)))
            host)
        (is (= others (sut/cleanup-urls (str host "/") others))
            "Without articles, every page is kept")))))

(deftest cleanup-urls-dated-path-test
  (testing "articles filed by date are kept next to the ones of a section, unlike the other pages"
    (let [urls (fn [& paths] (map #(str "http://news.a.com" %) paths))
          articles (urls "/2026/first-article" "/2026-12-08/second-article/" "/2026/12/08/third-article"
                         "/2026/Dec/8/fourth-article" "/2026-12-08-fifth-article.html" "/1999/old-article?ref=home")
          section (urls "/news-clip/one" "/news-clip/two" "/news-clip/three")
          others (urls "/pricing-plans" "/2026/" "/2026/12/" "/2026-12-08/" "/2026/12/?ref=home" "/20265/a-product")]
      (is (= (concat articles section)
             (sut/cleanup-urls "http://news.a.com/" (concat others articles section))))
      (is (= (concat others articles)
             (sut/cleanup-urls "http://news.a.com/" (concat others articles)))
          "Dates alone do not tell that the other pages are not articles"))))

(deftest blog-url?-test
  (is (sut/blog-url? "http://example.com/blog/my-post")
      "Standard /blog/ prefix")
  (is (sut/blog-url? "http://example.com/article/my-post")
      "Singular /article/ prefix")
  (is (sut/blog-url? "http://example.com/articles/my-post")
      "Plural /articles/ prefix - helionenergy.com uses this")
  (is (sut/blog-url? "http://example.com/news/my-post")
      "/news/ prefix")
  (is (sut/blog-url? "http://example.com/insights/my-post")
      "/insights/ prefix")
  (is (sut/blog-url? "http://example.com/library/my-post")
      "/library/ prefix - design.google uses this")
  (is (sut/blog-url? "http://example.com/post/my-post")
      "/post/ prefix")
  (is (not (sut/blog-url? "http://example.com/about"))
      "Non-blog URLs should not match")
  (is (not (sut/blog-url? "http://example.com/blog/"))
      "Blog root should not match")
  (is (not (sut/blog-url? "http://example.com/news/"))
      "News root should not match")
  (is (not (sut/blog-url? "http://example.com/blog/category/tech"))
      "Category pages should not match")
  (is (not (sut/blog-url? "http://example.com/blog/author/john"))
      "Author pages should not match"))

