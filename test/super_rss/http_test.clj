(ns super-rss.http-test
  (:require [clojure.test :refer [deftest is testing]]
            [super-rss.error :as error]
            [super-rss.http :as sut]
            [super-rss.impl.normal :as normal])
  (:import [com.sun.net.httpserver HttpHandler HttpServer]
           [java.net InetSocketAddress]
           [java.util.concurrent CountDownLatch Executors TimeUnit]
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
  "Call `f` with the url of a server whose first response never ends, and a promise
   delivered once the client has hung up on it. Later responses are empty."
  [status content-type f]
  (let [hung-up (promise)
        served? (atom false)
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
                          (if (compare-and-set! served? false true)
                            (try
                              (while (not @stopped?)
                                (.write body (byte-array 65536)))
                              (catch java.io.IOException _
                                (deliver hung-up true)))
                            (.close exchange))))))
    (.start server)
    (try
      (f (str "http://127.0.0.1:" (.getPort (.getAddress server)) "/feed") hung-up)
      (finally
        (reset! stopped? true)
        (.stop server 0)
        (.shutdownNow pool)))))

(deftest rejected-response-is-closed-test
  (testing "remus throws on these without closing the body, which would hold the connection open"
    (doseq [[status content-type] [[500 "text/html"]
                                   [200 "text/html"]]]
      (testing (str status " " content-type)
        (with-endless-response status content-type
          (fn [url hung-up]
            (normal/fetch-rss url {:timeout 2000})
            (is (true? (deref hung-up 3000 :still-open)))))))))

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
