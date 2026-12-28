(ns super-rss.html-test
  (:require [clojure.test :refer [are deftest is testing]]
            [super-rss.html :as sut]
            [super-rss.test-site :as site]))

(deftest clean-title-test
  (are [x y] (= x (#'sut/clean-title y))
    ; Basic trimming
    "iOS" "iOS "
    "iOS" " iOS"
    "iOS" "  iOS  "
    ; Pipe separator
    "iOS 15 Update Impact on Open Tracking" "iOS 15 Update Impact on Open Tracking | Bird"
    "iOS 15 Update Impact on Open Tracking" "iOS 15 Update Impact on Open Tracking || Bird"
    ; Whitespace around pipes
    "Title" "Title   |   Subtitle"
    "Title" "Title|Subtitle"
    "Article" "Article   |Subtitle"
    "Article" "Article|   Subtitle"
    ; No pipe
    "Simple Title" "Simple Title"
    "Simple Title" "  Simple Title  "
    ; Pipe at end
    "Title" "Title |"
    "Title" "Title|"
    "Title" "Title   |   "
    ; Only non-empty content
    nil nil
    "" ""
    "" "   "
    "" "|"
    "" "  |  "
    ; Non-string inputs
    nil 123
    nil []
    nil {}))

(defn- raised
  "The ex-data of what `f` throws, or `:nothing-raised`."
  [f]
  (try (f) :nothing-raised (catch Exception e (ex-data e))))

(deftest error-page-test
  (site/with-site {"/article" "<html><head><title>An article | Site</title><meta name=\"description\" content=\"About it\"></head></html>"
                   "/challenge" site/challenge
                   "/hang-up" site/hang-up}
    (fn [requests]
      (let [article (str site/url "/article")
            gone (str site/url "/gone")
            challenge (str site/url "/challenge")]
        (testing "an error page is raised, not parsed"
          (doseq [fetch [sut/fetch sut/fetch-hickory]]
            (is (= {:super-rss/error :http-status :status 404 :url gone :cause "HTTP 404"}
                   (raised #(fetch gone {}))))
            (is (= :challenge (:super-rss/error (raised #(fetch challenge {})))))
            (is (some? (fetch article {})))))

        (testing "extract-simple-html-meta has nothing to say about an error page"
          (doseq [url [gone challenge]]
            (is (= {:title nil :description nil} (sut/extract-simple-html-meta url))))
          (is (= {:title "An article" :description "About it"} (sut/extract-simple-html-meta article))))

        (testing "extract-simple-html-meta still raises when there is no response"
          (is (thrown? java.io.IOException (sut/extract-simple-html-meta (str site/url "/hang-up")))))

        (testing "extract-html-meta raises, and needs a single request"
          (is (= :http-status (:super-rss/error (raised #(sut/extract-html-meta gone)))))
          (reset! requests [])
          (is (= {:title "An article" :description "About it" :published-date nil :link article}
                 (sut/extract-html-meta article)))
          (is (= ["/article"] @requests)))))))
