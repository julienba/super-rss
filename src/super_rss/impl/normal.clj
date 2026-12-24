(ns super-rss.impl.normal
  (:require [babashka.http-client.interceptors :as interceptors]
            [clojure.string :as string]
            [clojure.tools.logging :as log]
            [net.cgrand.enlive-html :as html]
            [remus :as remus]
            [super-rss.error :as error]
            [super-rss.html :as rss.html]
            [super-rss.http :as http]
            [super-rss.util :as util])
  (:import [java.io ByteArrayInputStream InputStream]
           [java.net SocketTimeoutException]
           [java.util.concurrent ExecutionException FutureTask TimeUnit TimeoutException]))

(defn- body-looks-like-rss?
  "Check if body content clearly looks like an RSS/Atom/RDF feed.
   Used as fallback when content-type is incorrect (e.g., text/html for RSS)."
  [body]
  (when body
    ;; The element name must end the token, otherwise every <feed-item> custom
    ;; element and every <rdf:Description> metadata block reads as a feed.
    ;; Attribute order is irrelevant: xmlns is not required to come first.
    (re-find #"(?i)<(?:[a-z][\w.-]*:)?(?:rss|feed|RDF)(?=[\s/>])" body)))

(defn valid-rss-response?
  "Check if HTTP response looks like a valid RSS/Atom feed.
   Returns true if:
   - Status is 200, AND
   - Content-Type indicates XML/RSS/Atom with valid XML body, OR
   - Body clearly looks like RSS/Atom feed (fallback for misconfigured servers)"
  [{:keys [status headers body]}]
  (and (= 200 status)
       (or
        ;; Primary: Content-type indicates RSS/XML AND body starts with XML
        (and (re-find #"(?i)(xml|rss|atom)" (get headers "content-type" ""))
             (when body
               (re-find #"(?i)^\s*(<\?xml|<rss|<feed|<RDF)" body)))
        ;; Fallback: Body clearly looks like RSS/Atom (for wrong content-type)
        (body-looks-like-rss? body))))

(defn validate-rss-url
  "Check if a URL returns valid RSS content. Returns the URL if valid, nil otherwise.
   With `:throw?` a request that failed - a challenge, a 403 - is raised classified
   rather than reported as \"not a feed\"."
  [url {:keys [timeout throw?]}]
  (try
    (let [response (http/get url {:timeout-ms (or timeout 10000)
                                  :headers {"User-Agent" "super-rss rss-validator"}})]
      (if (valid-rss-response? response)
        url
        ; A challenge or a 403 is a different answer from "this is not a feed"
        (let [error (error/classify-response response)]
          (log/infof "RSS URL %s does not return valid RSS (%s, content-type: %s)"
                     url (or error :not-a-feed) (get-in response [:headers "content-type"]))
          (when (and error throw?)
            (throw (error/response-error url response)))
          nil)))
    (catch Exception e
      (log/debugf "Failed to validate RSS URL %s: %s" url (ex-message e))
      (when throw?
        (throw (error/feed-error url e)))
      nil)))

(defn- feed-url->absolute-feed-url [website-url feed-url]
  (util/url->absolute-url (util/get-base-url website-url) feed-url))

(defn- find-feed-url' [website-url content]
  (if-let [correct-feed-url (->> (html/select content [:link])
                                 (filter #(get #{"application/atom+xml" "application/rss+xml" "text/xml"}
                                               (get-in % [:attrs :type])))
                                 first
                                 :attrs :href)]
    correct-feed-url
    (when-let [link-feed-url (->> (html/select content [:a])
                                  (filter (fn [node]
                                            (and (re-find #"(?i)RSS" (apply str (:content node)))
                                                 (get-in node [:attrs :href])
                                                 (or (string/starts-with? (get-in node [:attrs :href]) "/")
                                                     (string/starts-with? (get-in node [:attrs :href]) (util/get-base-url website-url))))))
                                  first
                                  :attrs :href)]
      link-feed-url)))

(defn find-feed-url
  "Find and validate RSS feed URL from a website.
   Returns the absolute feed URL if valid, nil otherwise."
  [website-url {:keys [throw?] :as opts}]
  (try
    (let [content (rss.html/fetch website-url {"User-Agent" "super-rss rss-reader"} opts)]
      (when-let [feed-url (find-feed-url' website-url content)]
        (let [absolute-url (feed-url->absolute-feed-url website-url feed-url)]
          (validate-rss-url absolute-url opts))))
    (catch Exception e
      (log/debugf "Failed to find feed URL for %s: %s" website-url (ex-message e))
      (when throw?
        (throw (error/feed-error website-url e)))
      nil)))

(def ^:private default-content-type
  "remus fails with a NullPointerException on a response without a Content-Type. Calling
   it XML has the body parsed: a feed is read, anything else fails to parse.
   `application/xml` rather than `text/xml`, for which the reader ignores the encoding
   the document declares."
  {:name ::default-content-type
   :response (fn [response]
               (update response :headers #(merge {"content-type" "application/xml"} %)))})

(defn- parse-url
  "`remus/parse-url`, closing the response body whatever happens. remus throws on a
   non-200 or non-XML response without closing it, which leaves the connection open."
  [url opts]
  (let [body (atom nil)
        ; Last in the chain is first to see the response, before the body gets wrapped
        ; for decompression, which can itself throw
        capture-body {:name ::capture-body
                      :response (fn [response]
                                  (reset! body (:body response))
                                  response)}]
    (try
      (remus/parse-url url (assoc opts :interceptors
                                  (conj interceptors/default-interceptors
                                        default-content-type
                                        capture-body)))
      (finally
        (some-> ^InputStream @body .close)))))

(defn- with-deadline
  "Call `f`, giving up with a SocketTimeoutException after `timeout-ms`,
   0 meaning no limit as it does for OkHttp.
   The HTTP client under remus can only bound the wait for the headers, so a feed that
   stalls halfway through its body has to be interrupted from outside. The thread is a
   daemon so that an abandoned fetch cannot keep the JVM alive."
  [timeout-ms f]
  (let [task (FutureTask. ^Callable f)]
    (doto (Thread. task "super-rss-fetch")
      (.setDaemon true)
      (.start))
    (try
      (if (zero? timeout-ms)
        (.get task)
        (.get task timeout-ms TimeUnit/MILLISECONDS))
      (catch ExecutionException e
        (throw (ex-cause e)))
      (catch TimeoutException _
        (throw (SocketTimeoutException. (format "No complete feed after %s ms" timeout-ms))))
      (finally
        (.cancel task true)))))

(defn- parse-rss-from-body
  "Parse RSS feed from body string. Used as fallback when server returns
   wrong content-type but body contains valid RSS.
   Note: remus/parse returns flat map (not wrapped in :feed like parse-url)."
  [body]
  (when (body-looks-like-rss? body)
    (let [stream (ByteArrayInputStream. (.getBytes body "UTF-8"))
          feed (remus/parse stream)]
      {:title (some-> (:title feed) (string/trim))
       :description (some-> (:description feed) (string/trim))
       :entries (:entries feed)})))

(defn- status-error
  "Classify a failure `e` raised by remus, which drops the headers and body a challenge
   is recognised by. When the status leaves room for one, fetch again to look at them.
   The second response only ever upgrades the failure to a challenge: anything else it
   says, or its own failure, must not replace what remus was told."
  [url e {:keys [timeout]}]
  (let [response (when (error/possible-challenge? e)
                   (try
                     (http/get url {:timeout-ms (or timeout 10000)
                                    :headers {"User-Agent" "super-rss rss-reader"}})
                     (catch Exception fetch-e
                       (log/debugf "Classification fetch failed for %s: %s" url (ex-message fetch-e))
                       nil)))]
    (if (= :challenge (error/classify-response response))
      (error/response-error url response e)
      (error/feed-error url e))))

(defn fetch-rss
  "Fetch feed, works with all RSS format.
   Falls back to manual parsing when server returns wrong content-type."
  [url {:keys [timeout throw?] :as opts}]
  (try
    (let [{:keys [feed]} (with-deadline (or timeout 10000)
                           #(parse-url url {:insecure? true
                                            :headers {"User-Agent" "super-rss rss-reader"}}))]
      {:title (some-> (:title feed) (string/trim))
       :description (some-> (:description feed) (string/trim))
       :entries (:entries feed)})
    (catch RuntimeException e
      (let [msg (ex-message e)]
        ;; Check if this is a content-type error - try fallback parsing
        (if (and msg (string/includes? msg "Non-XML response"))
          (do
            (log/debugf "Content-type mismatch for %s, attempting body parse" url)
            (try
              (let [response (http/get url {:timeout-ms (or timeout 10000)
                                            :headers {"User-Agent" "super-rss rss-reader"}})
                    body (:body response)]
                (or (parse-rss-from-body body)
                    (do
                      (log/errorf "Fallback parse failed for %s" url)
                      (when throw?
                        ; A challenge or a 403 on the fallback fetch is the real story,
                        ; not the content-type error that sent us here
                        (throw (if (error/classify-response response)
                                 (error/response-error url response e)
                                 (error/feed-error url e)))))))
              (catch Exception fetch-e
                (log/errorf "Fallback fetch failed for %s: %s" url (ex-message fetch-e))
                (when throw? (throw (error/feed-error url fetch-e))))))
          (do
            (log/errorf "Fail to fetch url %s : %s" url msg)
            (when throw? (throw (status-error url e opts)))))))
    ; No catch for ExceptionInfo: it extends RuntimeException, so the branch above
    ; already has it. feed-error digs a status out of the cause chain regardless.
    (catch Exception e
      (log/errorf "Fail to fetch url %s : %s" url (ex-message e))
      (when throw?
        (throw (error/feed-error url e))))))
