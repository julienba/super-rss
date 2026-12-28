# AGENTS.md

super-rss is a Clojure library that generates an RSS feed for any website, including ones that publish no native feed.

`get-feed` in `src/super_rss/core.clj` is the entry point. It tries strategies in order and returns the first that get result; one that throws is skipped:

1. `:find-rss-url`: find a feed link in the page, then fetch it
2. `:sitemap`: build a feed from article URLs in an XML sitemap
3. `:smart-links`: scrape repeated article entries out of the HTML
4. `:flat-smart-links`: same, without looking for a list structure

`:direct-rss` treats the URL as the feed itself. It only runs when asked for with `:method` or `:method-options`.

## Commands

- `bb check`: lint, outdated-deps check and tests.
- `bb test`, `bb lint`, `bb outdated-check`: the same, one at a time.
- `clojure -M:test:test-runner --focus super-rss.date-test`: one test namespace, or one test with `ns/test-name`.
- `bb outdated`: upgrades `deps.edn` in place.
- `clj-nrepl-eval --discover-ports`, then `clj-nrepl-eval -p <port> "<code>"`: evaluate in a running REPL. State persists between calls, so require edited namespaces with `:reload`.

CI fails when any dependency declared in `deps.edn` is not at its latest version.

## HTTP and errors

There are two HTTP clients, and they behave differently:

- `remus`, used by `fetch-rss`, goes through `babashka.http-client` and the JDK client. It cannot bound a body that stalls, so the fetch runs under `with-deadline`. It reports a non-200 as a bare exception with the status in the message, and an unresolved host as a `ConnectException`.
- Everything else goes through `super-rss.http`, a wrapper around ok-http. Timeouts only take effect through its `:timeout-ms`.

`super-rss.error` turns failures into `:dns`, `:timeout`, `:http-status`, `:challenge`, `:parse` or `:unknown`. Callers use this to decide whether to retry, so a new failure mode belongs there. The README section "Telling failures apart" documents it for users.

In tests, describe a website with `test-site/with-site`, which stubs `super-rss.http/get`. Use a local server, as `http_test.clj` does, only for the HTTP clients themselves: timeouts, encodings, and feeds read by `remus`.

## Known limits

- Dates scraped from HTML are best effort.
- The sitemap strategy only reads XML sitemaps, not `.gz`, 3 articles.

