(ns super-rss.http
  (:require [exoscale.ok-http :as client])
  (:refer-clojure :exclude [get])
  (:import [java.io File]
           [okhttp3 Cache OkHttpClient OkHttpClient$Builder]))

(defn- create-temp-dir [prefix]
  (let [temp-file (File/createTempFile prefix "")
        temp-dir-path (.getAbsolutePath temp-file)]
    (.delete temp-file)
    (let [temp-dir (File. temp-dir-path)]
      (.mkdirs temp-dir)
      (.getAbsolutePath temp-dir))))

(defn create-cached-client
  "Creates an OkHttp client with a cache."
  [{:keys [cache-path cache-size]
    :or {cache-path (create-temp-dir "http-cache")
         ; 10 MB
         cache-size (* 10 1024 1024)}}]
  (let [cache-dir (File. cache-path)
        cache (Cache. cache-dir cache-size)
        builder (doto (OkHttpClient$Builder.)
                  (.cache cache))]
    (.build builder)))

(def ^OkHttpClient default-client
  (delay (create-cached-client {})))

(def default-opts
  {:response-body-decoder :string
   :throw-on-error false})

(defn- with-timeout
  "ok-http takes timeouts on the client only and silently ignores them on a request.
   The call timeout bounds the whole exchange, body included, except for a DNS lookup,
   which OkHttp cannot interrupt. The per-phase ones default to 10s, so they have to follow or they would cut a longer `timeout-ms` short.
   The derived client shares the connection pool and cache of `client`."
  ^OkHttpClient [client timeout-ms]
  (client/client client {:call-timeout timeout-ms
                         :connect-timeout timeout-ms
                         :read-timeout timeout-ms
                         :write-timeout timeout-ms}))

(defn- request
  "`:timeout-ms` bounds the whole request; without it the client's own timeouts apply."
  [{:keys [client timeout-ms] :as req}]
  (let [client (cond-> (or client @default-client)
                 timeout-ms (with-timeout timeout-ms))
        req (merge default-opts
                   req)]
    (client/request client (dissoc req :client :timeout-ms))))

(defn get
  "Convenience wrapper for `request` with method `:get`"
  ([url] (get url nil))
  ([url opts]
   (let [opts (assoc opts :url url :method :get)]
     (request opts))))

(defn delete
  "Convenience wrapper for `request` with method `:delete`"
  ([url] (delete url nil))
  ([url opts]
   (let [opts (assoc opts :url url :method :delete)]
     (request opts))))

(defn head
  "Convenience wrapper for `request` with method `:head`"
  ([url] (head url nil))
  ([url opts]
   (let [opts (assoc opts :url url :method :head)]
     (request opts))))

(defn post
  "Convenience wrapper for `request` with method `:post`"
  ([url] (post url nil))
  ([url opts]
   (let [opts (assoc opts :url url :method :post)]
     (request opts))))

(defn patch
  "Convenience wrapper for `request` with method `:patch`"
  ([url] (patch url nil))
  ([url opts]
   (let [opts (assoc opts :url url :method :patch)]
     (request opts))))

(defn put
  "Convenience wrapper for `request` with method `:put`"
  ([url] (put url nil))
  ([url opts]
   (let [opts (assoc opts :url url :method :put)]
     (request opts))))
