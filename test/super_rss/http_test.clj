(ns super-rss.http-test
  (:require [clojure.java.io :as io]
            [clojure.string :as string]
            [clojure.test :refer [deftest is testing]]
            [super-rss.core :as core]
            [super-rss.error :as error]
            [super-rss.html :as html]
            [super-rss.http :as sut]
            [super-rss.impl.normal :as normal])
  (:import [com.sun.net.httpserver HttpHandler HttpServer]
           [java.net InetSocketAddress]
           [java.util.concurrent CountDownLatch Executors TimeUnit]
           [java.util.zip GZIPOutputStream]
           [okhttp3 OkHttpClient]))

(defn- with-server
  "Call `f` with the base url of a local server.
   /ok answers at once, /stalled-headers never answers, and /stalled-body sends the
   headers and the start of a body, then nothing more."
  [f]
  (let [release (CountDownLatch. 1)
        stall #(.await release 5 TimeUnit/SECONDS)
        pool (Executors/newCachedThreadPool)
        server (HttpServer/create (InetSocketAddress. "127.0.0.1" 0) 0)]
    (.setExecutor server pool)
    (.createContext server "/"
                    (reify HttpHandler
                      (handle [_ exchange]
                        (with-open [exchange exchange]
                          (let [path (.getPath (.getRequestURI exchange))]
                            (when (= "/stalled-headers" path) (stall))
                            (.add (.getResponseHeaders exchange) "Content-Type" "application/xml")
                            (.sendResponseHeaders exchange 200 0)
                            (doto (.getResponseBody exchange)
                              (.write (.getBytes "hello"))
                              (.flush))
                            (when (= "/stalled-body" path) (stall)))))))
    (.start server)
    (try
      (f (str "http://127.0.0.1:" (.getPort (.getAddress server))))
      (finally
        (.countDown release)
        (.stop server 0)
        (.shutdownNow pool)))))

(defn- timed
  "Returns [what `f` returned or threw, elapsed ms]."
  [f]
  (let [start (System/nanoTime)
        result (try (f) (catch Exception e e))]
    [result (quot (- (System/nanoTime) start) 1000000)]))

(deftest timeout-ms-is-honoured-test
  (with-server
    (fn [base-url]
      (testing "a server that stalls is given up on, before the headers or halfway through the body"
        (doseq [path ["/stalled-headers" "/stalled-body"]]
          (testing path
            (let [[result elapsed] (timed #(sut/get (str base-url path) {:timeout-ms 300}))]
              (is (instance? Exception result))
              (is (= :timeout (error/classify-exception result)))
              (is (< elapsed 3000))))))

      (testing "a server that answers in time is unaffected"
        (is (= "hello" (:body (sut/get (str base-url "/ok") {:timeout-ms 3000}))))
        (is (= "hello" (:body (sut/get (str base-url "/ok"))))))

      (testing "the caller's :timeout gets through feed validation"
        (let [[result elapsed] (timed #(normal/validate-rss-url (str base-url "/stalled-headers")
                                                                {:timeout 300 :throw? true}))]
          (is (= :timeout (:super-rss/error (ex-data result))))
          (is (< elapsed 3000)))))))

(deftest direct-fetch-honours-timeout-test
  (testing "remus goes through its own HTTP client, which has to be bounded separately"
    (with-server
      (fn [base-url]
        (doseq [path ["/stalled-headers" "/stalled-body"]]
          (testing path
            (let [[result elapsed] (timed #(normal/fetch-rss (str base-url path)
                                                             {:timeout 300 :throw? true}))]
              (is (= :timeout (:super-rss/error (ex-data result))))
              (is (< elapsed 3000)))))))))

(defn- with-endless-response
  "Call `f` with the url of a server whose response never ends, and a promise delivered
   once the client has hung up on it."
  [status content-type f]
  (let [hung-up (promise)
        stopped? (atom false)
        pool (Executors/newCachedThreadPool)
        server (HttpServer/create (InetSocketAddress. "127.0.0.1" 0) 0)]
    (.setExecutor server pool)
    (.createContext server "/"
                    (reify HttpHandler
                      (handle [_ exchange]
                        (.add (.getResponseHeaders exchange) "Content-Type" content-type)
                        (.sendResponseHeaders exchange status 0)
                        (let [body (.getResponseBody exchange)]
                          (try
                            (while (not @stopped?)
                              (.write body (byte-array 65536)))
                            (catch java.io.IOException _
                              (deliver hung-up true)))))))
    (.start server)
    (try
      (f (str "http://127.0.0.1:" (.getPort (.getAddress server)) "/feed") hung-up)
      (finally
        (reset! stopped? true)
        (.stop server 0)
        (.shutdownNow pool)))))

(deftest rejected-response-is-closed-test
  (testing "a body that is not read to the end does not hold the connection open"
    (with-endless-response 500 "text/html"
      (fn [url hung-up]
        (normal/fetch-rss url {:timeout 2000})
        (is (true? (deref hung-up 3000 :still-open)))))))

(defn- with-response
  "Call `f` with the url of a server answering `body`, encoded as `charset` and gzipped, and
   an atom counting the requests it got. A nil `content-type` sends no such header."
  [content-type ^String charset ^String body f]
  (let [requests (atom 0)
        server (HttpServer/create (InetSocketAddress. "127.0.0.1" 0) 0)]
    (.createContext server "/"
                    (reify HttpHandler
                      (handle [_ exchange]
                        (with-open [exchange exchange]
                          (swap! requests inc)
                          (when content-type
                            (.add (.getResponseHeaders exchange) "Content-Type" content-type))
                          (.add (.getResponseHeaders exchange) "Content-Encoding" "gzip")
                          (.sendResponseHeaders exchange 200 0)
                          (with-open [out (GZIPOutputStream. (.getResponseBody exchange))]
                            (.write out (.getBytes body charset)))))))
    (.start server)
    (try
      (f (str "http://127.0.0.1:" (.getPort (.getAddress server)) "/feed") requests)
      (finally
        (.stop server 0)))))

(defn- rss-titled-cafe [declared-encoding]
  (format "<?xml version=\"1.0\"%s?><rss version=\"2.0\"><channel><title>Caf\u00e9</title><link>https://example.com</link><description>d</description><item><title>A</title></item></channel></rss>"
          (if declared-encoding (format " encoding=\"%s\"" declared-encoding) "")))

(deftest feed-encoding-test
  (doseq [[description content-type sent-as declared]
          [["no Content-Type" nil "UTF-8" "UTF-8"]
           ["no Content-Type" nil "ISO-8859-1" "ISO-8859-1"]
           ["no charset, declared in the document" "text/xml" "ISO-8859-1" "ISO-8859-1"]
           ["no charset, declared in the document" "Text/XML" "windows-1252" "windows-1252"]
           ["no charset, declared in the document" "text/xml" "UTF-8" "UTF-8"]
           ["no charset, declared nowhere" "text/xml" "UTF-8" nil]
           ["a quoted charset, which remus does not read" "text/xml; charset=\"ISO-8859-1\"" "ISO-8859-1" "ISO-8859-1"]
           ["a charset in the header, declared nowhere else" "text/xml; charset=ISO-8859-1" "ISO-8859-1" nil]
           ["a charset in the header wins over the document" "text/xml; charset=UTF-8" "UTF-8" "ISO-8859-1"]
           ["a charset in the header wins over the document" "text/xml; charset=ISO-8859-1" "ISO-8859-1" "UTF-8"]
           ["a header charset the body is not in" "text/xml; charset=UTF-8" "ISO-8859-1" "ISO-8859-1"]
           ["UTF-8 that declares something else" "text/xml" "UTF-8" "ISO-8859-1"]
           ["UTF-8 that declares something else" "text/xml" "UTF-8" "utf-16"]
           ["UTF-8 that declares something else" "application/rss+xml" "UTF-8" "bogus"]
           ["UTF-16 with a BOM" "text/xml" "UTF-16" "UTF-16"]
           ["UTF-16 without a BOM" "text/html" "UTF-16LE" "UTF-16"]
           ["ISO-2022, which is valid UTF-8" "text/xml" "ISO-2022-JP-2" "ISO-2022-JP-2"]
           ["not an XML type" "text/html" "UTF-8" "UTF-8"]
           ["not an XML type" "text/html" "ISO-8859-1" "ISO-8859-1"]
           ["not an XML type" "text/plain" "windows-1252" "windows-1252"]
           ["not an XML type" "application/octet-stream" "UTF-8" nil]
           ["not an XML type, the document wins over its charset" "text/html; charset=UTF-8" "ISO-8859-1" "ISO-8859-1"]
           ["not an XML type, its charset is all there is" "text/html; charset=ISO-8859-1" "ISO-8859-1" nil]
           ["not an XML type, an unknown charset is ignored" "text/html; charset=bogus" "UTF-8" nil]
           ["not an XML type, a malformed charset is ignored" "text/html; charset=-" "UTF-8" nil]]]
    (testing (str description ": " (pr-str content-type) " sent as " sent-as)
      (with-response content-type sent-as (rss-titled-cafe declared)
        (fn [url requests]
          (let [feed (normal/fetch-rss url {:throw? true})]
            (is (= "Caf\u00e9" (:title feed)))
            (is (= 1 (count (:entries feed))))
            (is (= 1 @requests) "without falling back to a second request")))))))

(deftest real-feed-with-wrong-content-type-test
  (with-response "text/html" "UTF-8" (slurp (io/resource "normal/wrong_content_type_rss.xml"))
    (fn [url _]
      (let [feed (normal/fetch-rss url {:throw? true})]
        (is (= "Chris McCormick - News" (:title feed)))
        (is ((every-pred :title :published-date) (first (:entries feed))))))))

(deftest not-a-feed-test
  (doseq [content-type [nil "text/html" "application/json"]
          body ["<!doctype html><html><body><p>Tips & tricks</p></body></html>"
                "<html><body><p>Well formed</p></body></html>"
                "{\"not\": \"a feed\"}"
                ""]]
    (testing (str (pr-str content-type) " " (pr-str body))
      (with-response content-type "UTF-8" body
        (fn [url requests]
          (let [[result] (timed #(normal/fetch-rss url {:throw? true}))]
            (is (= :parse (:super-rss/error (ex-data result))))
            (is (= 1 @requests)))
          (is (nil? (normal/fetch-rss url {}))))))))

(deftest zero-timeout-means-no-limit-test
  (testing "0 is no limit for remus as well as for OkHttp"
    (let [slow-feed (fn [] (Thread/sleep 50) :feed)]
      (is (= :feed (#'normal/with-deadline 0 slow-feed)))
      (is (instance? java.net.SocketTimeoutException
                     (first (timed #(#'normal/with-deadline 1 slow-feed))))))
    (with-server
      (fn [base-url]
        (is (= "hello" (:body (sut/get (str base-url "/ok") {:timeout-ms 0}))))))))

(deftest with-timeout-test
  (let [base (OkHttpClient.)
        derived (#'sut/with-timeout base 30000)]
    (testing "a timeout longer than OkHttp's 10s defaults is not cut short by one of them"
      (is (= [30000 30000 30000 30000]
             [(.callTimeoutMillis derived) (.connectTimeoutMillis derived)
              (.readTimeoutMillis derived) (.writeTimeoutMillis derived)])))
    (testing "the original client is untouched and its connection pool is shared"
      (is (= 10000 (.readTimeoutMillis base)))
      (is (identical? (.connectionPool base) (.connectionPool derived))))))

(defn- with-site
  "Call `f` with the base url of a server answering `pages`, a map of path to [status body],
   and an atom listing the paths requested. Any other path answers a 404 page.
   A `%s` in a body stands for the base url. A nil page hangs up without answering."
  [pages f]
  (let [requests (atom [])
        server (HttpServer/create (InetSocketAddress. "127.0.0.1" 0) 0)
        base-url (str "http://127.0.0.1:" (.getPort (.getAddress server)))]
    (.createContext server "/"
                    (reify HttpHandler
                      (handle [_ exchange]
                        (with-open [exchange exchange]
                          (let [path (.getPath (.getRequestURI exchange))]
                            (swap! requests conj path)
                            (when-let [[status body] (get pages path [404 "<html><head><title>Not found</title></head></html>"])]
                              (let [content (.getBytes (string/replace body "%s" base-url))]
                                (.sendResponseHeaders exchange status (count content))
                                (.write (.getResponseBody exchange) content))))))))
    (.start server)
    (try
      (f base-url requests)
      (finally
        (.stop server 0)))))

(defn- raised
  "The ex-data of what `f` throws, or `:nothing-raised`."
  [f]
  (try (f) :nothing-raised (catch Exception e (ex-data e))))

(def ^:private challenge-page
  "<html><head><title>Just a moment...</title><meta name=\"description\" content=\"Checking\"></head></html>")

(def ^:private article-page
  "<html><head><title>An article | Site</title><meta name=\"description\" content=\"About it\"></head></html>")

(deftest html-fetch-status-test
  (with-site {"/article" [200 article-page]
              "/challenge" [403 challenge-page]
              "/hang-up" nil}
    (fn [base-url requests]
      (testing "an error page is raised, not parsed"
        (doseq [fetch [html/fetch html/fetch-hickory]]
          (is (= {:super-rss/error :http-status :status 404 :url (str base-url "/gone") :cause "HTTP 404"}
                 (raised #(fetch (str base-url "/gone") {}))))
          (is (= :challenge (:super-rss/error (raised #(fetch (str base-url "/challenge") {})))))
          (is (some? (fetch (str base-url "/article") {})))))

      (testing "extract-simple-html-meta has nothing to say about an error page"
        (doseq [path ["/gone" "/challenge"]]
          (is (= {:title nil :description nil} (html/extract-simple-html-meta (str base-url path)))))
        (is (= {:title "An article" :description "About it"}
               (html/extract-simple-html-meta (str base-url "/article")))))

      (testing "extract-simple-html-meta still raises when there is no response"
        (is (thrown? java.io.IOException (html/extract-simple-html-meta (str base-url "/hang-up")))))

      (testing "extract-html-meta raises, and needs a single request"
        (is (= :http-status (:super-rss/error (raised #(html/extract-html-meta (str base-url "/gone"))))))
        (reset! requests [])
        (is (= {:title "An article" :description "About it" :published-date nil :link (str base-url "/article")}
               (html/extract-html-meta (str base-url "/article"))))
        (is (= ["/article"] @requests))))))

(def ^:private sitemap
  "<?xml version=\"1.0\"?><urlset>
   <url><loc>%s/blog/gone</loc></url><url><loc>%s/blog/article</loc></url></urlset>")

(deftest sitemap-status-test
  (testing "an article that answers an error is left out"
    (with-site {"/" [200 "<html></html>"] "/sitemap.xml" [200 sitemap] "/blog/article" [200 article-page]}
      (fn [base-url _]
        (is (= [(str base-url "/blog/article")]
               (map :link (:results (core/get-feed base-url {:method :sitemap :throw? true} {}))))))))

  (testing "a homepage that fails, with a status or without, does not hide /sitemap.xml"
    (doseq [homepage [[403 challenge-page] nil]]
      (with-site {"/" homepage "/sitemap.xml" [200 sitemap] "/blog/article" [200 article-page]}
        (fn [base-url _]
          (is (= 1 (count (:results (core/get-feed base-url {:method :sitemap :throw? true} {})))))))))

  (testing "a robots.txt that fails does not hide it either"
    (with-site {"/robots.txt" nil "/" [200 "<html></html>"] "/sitemap.xml" [200 sitemap] "/blog/article" [200 article-page]}
      (fn [base-url _]
        (is (= 1 (count (:results (core/get-feed base-url {:method :sitemap :throw? true} {}))))))))

  (testing "a homepage that was not the url asked for is not the reason a feed is missing"
    (doseq [homepage [[404 "gone"] [403 challenge-page] nil]]
      (with-site {"/" homepage "/blog" [200 "<html><body><p>Nothing yet</p></body></html>"]}
        (fn [base-url requests]
          (is (nil? (core/get-feed (str base-url "/blog") {:method :sitemap :throw? true} {})))
          (is (= ["/robots.txt" "/" "/sitemap.xml"] (dedupe @requests)))
          (is (nil? (core/get-feed (str base-url "/blog") {:throw? true} {})))))))

  (testing "without any sitemap the homepage's failure is raised"
    (with-site {"/" [403 challenge-page]}
      (fn [base-url requests]
        (is (= :challenge (:super-rss/error (raised #(core/get-feed base-url {:method :sitemap :throw? true} {})))))
        (is (= ["/robots.txt" "/" "/sitemap.xml"] @requests))
        (is (= :challenge (:super-rss/error (raised #(core/get-feed (str base-url "/") {:method :sitemap :throw? true} {}))))))))

  (testing "no sitemap on a healthy site is not a failure"
    (with-site {"/" [200 "<html></html>"]}
      (fn [base-url _]
        (is (nil? (core/get-feed base-url {:method :sitemap :throw? true} {})))))))

(defn- sitemap-of
  "A sitemap listing `paths`, newest first."
  [paths]
  (str "<?xml version=\"1.0\"?><urlset>"
       (string/join (map-indexed (fn [i path]
                                   (format "<url><loc>%%s%s</loc><lastmod>2026-05-%02d</lastmod></url>" path (- 28 i)))
                                 paths))
       "</urlset>"))

(defn- crawl
  "Run :sitemap on a site listing the articles `path->page`, in that order.
   Returns the entries, links reduced to their path, and the articles requested."
  [& path->page]
  (with-site (into {"/" [200 "<html></html>"]
                    "/sitemap.xml" [200 (sitemap-of (take-nth 2 path->page))]}
                   (map vec (partition 2 path->page)))
    (fn [base-url requests]
      (let [feed (core/get-feed base-url {:method :sitemap :throw? true} {})]
        {:entries (map #(update % :link string/replace base-url "") (:results feed))
         :requests (filter #(string/starts-with? % "/blog/") @requests)}))))

(deftest unreadable-article-test
  (testing "an article that exists but cannot be read is kept, titled after its URL"
    (doseq [page [[403 challenge-page] [403 "Forbidden"] [429 "Slow down"] [500 "Oops"] [503 "Later"]]]
      (testing page
        (is (= [{:title "First Post" :description nil :link "/blog/first-post" :published-date #inst "2026-05-28"}
                {:title "An article" :description "About it" :link "/blog/second-post" :published-date #inst "2026-05-27"}]
               (:entries (crawl "/blog/first-post" page
                                "/blog/second-post" [200 article-page])))))))
  (testing "an article that is gone, or does not answer, is left out"
    (doseq [page [[404 "Not found"] [410 "Gone"] nil]]
      (testing page
        (is (= ["/blog/second-post"]
               (map :link (:entries (crawl "/blog/first-post" page
                                           "/blog/second-post" [200 article-page])))))))))

(deftest sitemap-crawl-limit-test
  (let [paths (fn [prefix n] (map #(str "/blog/" prefix "-" %) (range n)))
        pages (fn [paths page] (interleave paths (repeat page)))
        live (paths "live" 40)]
    (testing "a healthy sitemap costs 3 article requests"
      (let [{:keys [entries requests]} (apply crawl (pages live [200 article-page]))]
        (is (= (take 3 live) (map :link entries)))
        (is (= (take 3 live) requests))))
    (testing "dead articles do not hide the ones behind them"
      (let [dead (paths "dead" 5)
            {:keys [entries requests]} (apply crawl (concat (pages dead [404 "Not found"])
                                                            (pages live [200 article-page])))]
        (is (= (take 3 live) (map :link entries)))
        (is (= (concat dead (take 3 live)) requests))))
    (testing "a sitemap of dead articles is given up on after 10"
      (let [dead (paths "dead" 20)
            {:keys [entries requests]} (apply crawl (pages dead [404 "Not found"]))]
        (is (empty? entries))
        (is (= (take 10 dead) requests))))))

(deftest challenged-homepage-test
  (with-site {"/" [403 challenge-page]}
    (fn [base-url _]
      (testing "every strategy reports the challenge"
        (let [error (raised #(core/get-feed (str base-url "/") {:throw? true} {}))]
          (is (= [:challenge 403] ((juxt :super-rss/error :status) error)))
          (is (= [[:find-rss-url :challenge] [:sitemap :challenge] [:smart-links :challenge] [:flat-smart-links :challenge]]
                 (map (juxt :method :super-rss/error) (:errors error))))))
      (testing "it is swallowed by default"
        (is (nil? (core/get-feed (str base-url "/") {} {})))))))
