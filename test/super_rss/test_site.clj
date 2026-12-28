(ns super-rss.test-site
  "A fake website for tests, made by stubbing `super-rss.http/get`.

   It does not cover a feed read by `fetch-rss`, which goes through remus and its own HTTP
   client, nor what depends on a real connection such as timeouts: see `http-test`."
  (:require [clojure.string :as string]
            [super-rss.http :as http])
  (:import [java.net URL]))

(def url "https://example.com")

(def hang-up
  "A page that closes the connection without answering"
  (java.io.IOException. "unexpected end of stream"))

(def challenge
  "Cloudflare's interstitial, recognised by its wording"
  [403 "<html><head><title>Just a moment...</title><meta name=\"description\" content=\"Checking\"></head></html>"])

(defn- page->response [page]
  (cond
    (instance? Throwable page) (throw page)
    (string? page) {:status 200 :headers {} :body page}
    :else (let [[status body headers] page]
            {:status status :headers (or headers {}) :body body})))

(defn- url->path
  "The path `pages` knows a page by. Raises on a relative URL, as the real client does."
  [page-url]
  (let [path (string/replace-first (str (URL. page-url)) url "")]
    (if (= "" path) "/" path)))

(defn with-site
  "Call `f` while `url` serves `pages`, with an atom listing the paths requested.
   `pages` maps a path to a page: a body, `[status body]`, `[status body headers]` or an
   exception to throw. Any other path answers a 404.
   Realize lazy results inside `f`: a request made after it returns is a real one."
  [pages f]
  (let [requests (atom [])]
    (with-redefs [http/get (fn [page-url & _]
                             (let [path (url->path page-url)]
                               (swap! requests conj path)
                               (page->response (get pages path [404 "<html><head><title>Not found</title></head></html>"]))))]
      (f requests))))
