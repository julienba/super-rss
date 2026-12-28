(ns super-rss.core-wiring-test
  "The classifier is unit-tested in error-test; these pin the wiring, which is where
   a classified exception is easiest to lose."
  (:require [clojure.test :refer [deftest is testing]]
            [remus]
            [super-rss.core :as sut]
            [super-rss.http]))

(def ^:private challenge-response
  {:status 403
   :headers {"server" "cloudflare"
             "cf-mitigated" "challenge"
             "content-type" "text/html; charset=UTF-8"}
   :body "<!DOCTYPE html><html><head><title>Just a moment...</title></head></html>"})

(def ^:private feed-link-page
  {:status 200
   :headers {"content-type" "text/html"}
   :body "<html><head><link rel=\"alternate\" type=\"application/rss+xml\" href=\"/feed\"></head><body></body></html>"})

(defn- serving
  "Answer the page with a <link> to the feed, and the feed itself with `feed-response`."
  [feed-response]
  (fn [url & _]
    (if (re-find #"/feed" url)
      feed-response
      feed-link-page)))

(deftest challenge-is-classified-through-get-feed-test
  (testing "a bot challenge found while validating a discovered feed URL"
    (with-redefs [super-rss.http/get (serving challenge-response)]
      (testing "reaches the caller classified with :throw? true"
        (let [e (try (sut/get-feed "https://example.com" {:method-options [:find-rss-url] :throw? true} {})
                     (catch Exception e e))]
          (is (instance? Exception e))
          (is (= :challenge (:super-rss/error (ex-data e))))
          (is (= 403 (:status (ex-data e))))
          (is (= "https://example.com/feed" (:url (ex-data e))))))

      (testing "is still swallowed with the default :throw? false"
        (is (nil? (sut/get-feed "https://example.com" {:method-options [:find-rss-url]} {})))))))

(deftest direct-rss-status-is-classified-test
  (testing "the non-2xx remus reports in a bare RuntimeException message survives as :http-status"
    (with-redefs [remus/parse-url (fn [& _]
                                    (throw (RuntimeException.
                                            "Non-200 status code, status: 504, url: https://example.com/feed, content-type: text/html")))]
      (let [e (try (sut/get-feed "https://example.com/feed" {:method :direct-rss :throw? true} {})
                   (catch Exception e e))]
        (is (= :http-status (:super-rss/error (ex-data e))))
        (is (= 504 (:status (ex-data e))))))))

(defn- remus-status-error [status]
  (RuntimeException.
   (format "Non-200 status code, status: %s, url: https://example.com/feed, content-type: text/html" status)))

(defn- direct-rss-failure
  "Run :direct-rss with remus raising `status` and the classification fetch answered by
   `http-get`. Returns the ex-data raised, if any, and how many times it was fetched again."
  [status http-get opts]
  (let [fetches (atom 0)]
    (with-redefs [remus/parse-url (fn [& _] (throw (remus-status-error status)))
                  super-rss.http/get (fn [& args]
                                       (swap! fetches inc)
                                       (apply http-get args))]
      (let [result (try (sut/get-feed "https://example.com/feed" (merge {:method :direct-rss} opts) {})
                        (catch Exception e (ex-data e)))]
        {:result result :fetches @fetches}))))

(deftest direct-rss-challenge-is-classified-test
  (testing "a status Cloudflare challenges with is fetched again to look at the headers"
    (doseq [status [403 429 503]]
      (let [{:keys [result fetches]} (direct-rss-failure status
                                                         (constantly (assoc challenge-response :status status))
                                                         {:throw? true})]
        (is (= :challenge (:super-rss/error result)))
        (is (= status (:status result)))
        (is (= "https://example.com/feed" (:url result)))
        (is (= 1 fetches)))))

  (testing "the original failure stands when the second fetch shows no challenge"
    (doseq [[description http-get]
            {"origin refusal" (constantly {:status 403 :headers {"server" "cloudflare"} :body "Forbidden"})
             "another status" (constantly {:status 504 :headers {} :body ""})
             "success" (constantly {:status 200 :headers {} :body "<rss></rss>"})
             "timeout" (fn [& _] (throw (java.net.SocketTimeoutException. "timeout")))}]
      (testing description
        (let [{:keys [result fetches]} (direct-rss-failure 403 http-get {:throw? true})]
          (is (= 1 fetches))
          (is (= :http-status (:super-rss/error result)))
          (is (= 403 (:status result)))))))

  (testing "no second request when it could not change the answer"
    (is (= 0 (:fetches (direct-rss-failure 404 (constantly challenge-response) {:throw? true}))))
    (is (= {:result nil :fetches 0}
           (direct-rss-failure 403 (constantly challenge-response) {:throw? false})))))

(deftest dns-is-classified-test
  (testing "an unresolvable host reaches the caller as :dns"
    (with-redefs [remus/parse-url (fn [& _] (throw (java.net.UnknownHostException. "blog.alpharun.com")))]
      (let [e (try (sut/get-feed "https://blog.alpharun.com/feed" {:method :direct-rss :throw? true} {})
                   (catch Exception e e))]
        (is (= :dns (:super-rss/error (ex-data e))))))))

(def ^:private crawlable-site
  "Bodies by path, so that every request the strategies know how to make gets made."
  {"/" "<html><head></head><body><a href=\"/feed\">RSS</a></body></html>"
   "/feed" "not a feed"
   "/sitemap.xml" "<?xml version=\"1.0\"?><sitemapindex><sitemap><loc>https://example.com/posts.xml</loc></sitemap></sitemapindex>"
   "/posts.xml" "<?xml version=\"1.0\"?><urlset><url><loc>https://example.com/blog/a-post</loc></url></urlset>"
   "/blog/a-post" "<html><head><title>A post</title></head></html>"})

(deftest timeout-reaches-every-request-test
  (testing "the caller's :timeout is passed on by every strategy, whatever it fetches"
    (doseq [[method paths] {:find-rss-url #{"/" "/feed"}
                            :sitemap #{"/robots.txt" "/" "/sitemap.xml" "/posts.xml" "/blog/a-post"}
                            :smart-links #{"/"}
                            :flat-smart-links #{"/"}}]
      (testing method
        (let [requests (atom [])]
          (with-redefs [super-rss.http/get
                        (fn [url opts]
                          (let [path (subs url (count "https://example.com"))
                                body (crawlable-site path)]
                            (swap! requests conj [path (:timeout-ms opts)])
                            {:status (if body 200 404) :headers {} :body (or body "")}))]
            (sut/get-feed "https://example.com/" {:method method :timeout 1234} {}))
          (is (= paths (set (map first @requests))))
          (is (= #{1234} (set (map second @requests)))))))))

(deftest default-timeout-test
  (testing "a missing or nil :timeout falls back to the default"
    (doseq [opts [{} {:timeout nil}]]
      (let [timeouts (atom [])]
        (with-redefs [super-rss.http/get (fn [_url opts]
                                           (swap! timeouts conj (:timeout-ms opts))
                                           {:status 404 :headers {} :body ""})]
          (sut/get-feed "https://example.com/" (merge {:method :smart-links} opts) {}))
        (is (= [10000] @timeouts))))))

(deftest dead-domain-is-classified-test
  (testing "what the real HTTP clients raise for a domain that does not resolve"
    ; .invalid is reserved (RFC 2606), so only a resolver that answers for every domain
    ; would resolve it
    (doseq [method [:direct-rss :find-rss-url :sitemap]]
      (testing method
        (let [e (try (sut/get-feed "https://super-rss.invalid/feed" {:method method :throw? true} {})
                     (catch Exception e e))]
          (is (= :dns (:super-rss/error (ex-data e)))))))))
