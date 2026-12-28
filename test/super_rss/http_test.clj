(ns super-rss.http-test
  (:require [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]
            [super-rss.error :as error]
            [super-rss.http :as sut]
            [super-rss.impl.normal :as normal])
  (:import [com.sun.net.httpserver HttpHandler HttpServer]
           [java.net InetSocketAddress]
           [java.util.concurrent CountDownLatch Executors TimeUnit]
           [java.util.zip GZIPOutputStream]
           [okhttp3 OkHttpClient]))

(defn- with-server
  "Call `f` with the base url of a local server that passes each exchange to `handle`."
  [handle f]
  (let [pool (Executors/newCachedThreadPool)
        server (HttpServer/create (InetSocketAddress. "127.0.0.1" 0) 0)]
    (.setExecutor server pool)
    (.createContext server "/" (reify HttpHandler
                                 (handle [_ exchange] (handle exchange))))
    (.start server)
    (try
      (f (str "http://127.0.0.1:" (.getPort (.getAddress server))))
      (finally
        (.stop server 0)
        (.shutdownNow pool)))))

(defn- with-stalling-server
  "Call `f` with the base url of a local server.
   /ok answers at once, /stalled-headers never answers, and /stalled-body sends the
   headers and the start of a body, then nothing more."
  [f]
  (let [release (CountDownLatch. 1)
        stall #(.await release 5 TimeUnit/SECONDS)]
    (with-server
      (fn [exchange]
        (with-open [exchange exchange]
          (let [path (.getPath (.getRequestURI exchange))]
            (when (= "/stalled-headers" path) (stall))
            (.add (.getResponseHeaders exchange) "Content-Type" "application/xml")
            (.sendResponseHeaders exchange 200 0)
            (doto (.getResponseBody exchange)
              (.write (.getBytes "hello"))
              (.flush))
            (when (= "/stalled-body" path) (stall)))))
      (fn [base-url]
        (try
          (f base-url)
          (finally (.countDown release)))))))

(defn- timed
  "Returns [what `f` returned or threw, elapsed ms]."
  [f]
  (let [start (System/nanoTime)
        result (try (f) (catch Exception e e))]
    [result (quot (- (System/nanoTime) start) 1000000)]))

(deftest response-shape-test
  (testing "`super-rss.test-site` stands for this client, so it has to answer like it"
    (with-server
      (fn [exchange]
        (with-open [exchange exchange]
          (when-not (= "/hang-up" (.getPath (.getRequestURI exchange)))
            (.add (.getResponseHeaders exchange) "CF-Mitigated" "challenge")
            (.sendResponseHeaders exchange 403 0)
            (.write (.getResponseBody exchange) (.getBytes "refused")))))
      (fn [base-url]
        (is (= {:status 403 :headers {"cf-mitigated" "challenge"} :body "refused"}
               (-> (sut/get (str base-url "/"))
                   (select-keys [:status :headers :body])
                   (update :headers select-keys ["cf-mitigated"])))
            "an error status is returned, with lower case header names")
        (is (thrown? java.io.IOException (sut/get (str base-url "/hang-up"))))))))

(deftest timeout-ms-is-honoured-test
  (with-stalling-server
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
    (with-stalling-server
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
        stopped? (atom false)]
    (with-server
      (fn [exchange]
        (.add (.getResponseHeaders exchange) "Content-Type" content-type)
        (.sendResponseHeaders exchange status 0)
        (let [body (.getResponseBody exchange)]
          (try
            (while (not @stopped?)
              (.write body (byte-array 65536)))
            (catch java.io.IOException _
              (deliver hung-up true)))))
      (fn [base-url]
        (try
          (f (str base-url "/feed") hung-up)
          (finally (reset! stopped? true)))))))

(deftest rejected-response-is-closed-test
  (testing "a body that is not read to the end does not hold the connection open"
    (with-endless-response 500 "text/html"
      (fn [url hung-up]
        (normal/fetch-rss url {:timeout 2000})
        ; Under load the JDK client can take a little over 3s to close the connection
        (is (true? (deref hung-up 10000 :still-open)))))))

(defn- with-response
  "Call `f` with the url of a server answering `body`, encoded as `charset` and gzipped, and
   an atom counting the requests it got. A nil `content-type` sends no such header."
  [content-type ^String charset ^String body f]
  (let [requests (atom 0)]
    (with-server
      (fn [exchange]
        (with-open [exchange exchange]
          (swap! requests inc)
          (when content-type
            (.add (.getResponseHeaders exchange) "Content-Type" content-type))
          (.add (.getResponseHeaders exchange) "Content-Encoding" "gzip")
          (.sendResponseHeaders exchange 200 0)
          (with-open [out (GZIPOutputStream. (.getResponseBody exchange))]
            (.write out (.getBytes body charset)))))
      (fn [base-url]
        (f (str base-url "/feed") requests)))))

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
    (with-stalling-server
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
