(ns super-rss.date
  (:require [clojure.string :as string]
            [java-time :as jt])
  (:import [java.time ZoneId]))

(def common-format ["yyyy/MM/dd" "dd/MM/yyyy" "MM/dd/yyyy" "MMMM d, yyyy"
                    "MMM dd yyyy" "mmm dd yyyy" "MMM dd, yyyy"
                    "d MMMM, yyyy" "yyyy-MM-dd" "dd MMM yyyy"])

(def ^:private month-names-pattern
  "(?:January|February|March|April|May|June|July|August|September|October|November|December|Jan|Feb|Mar|Apr|Jun|Jul|Aug|Sept|Sep|Oct|Nov|Dec)\\.?")

(def ^:private date-subpattern
  (str "(?i:"
       month-names-pattern "\\s+\\d{1,2},?\\s+\\d{4}"
       "|"
       "\\d{1,2}\\s+" month-names-pattern ",?\\s+\\d{4}"
       "|"
       "\\d{4}[-/]\\d{2}[-/]\\d{2}"
       "|"
       "\\d{1,2}/\\d{1,2}/\\d{4}"
       ")"))

(def ^:private author-subpattern
  (str "(?:"
       "[\\p{L}\\p{N}][\\p{L}\\p{N}-]*(?:\\.[\\p{L}\\p{N}-]+)+"
       "|"
       "\\p{Lu}[\\p{L}\\p{M}'-]*\\.?(?:\\s+(?:(?:da|de|del|della|di|du|la|le|van|von|der|den|ter|ten)\\s+)?\\p{Lu}[\\p{L}\\p{M}'-]*\\.?){0,3}"
       ")"))

(def ^:private whole-date-re
  (re-pattern (str "^" date-subpattern "$")))

(def ^:private leading-date-re
  (re-pattern (str "^" date-subpattern "(?:\\s*[-–—|·•]\\s*|\\s+)")))

(def ^:private trailing-date-author-re
  (re-pattern (str "(?:\\s*[-–—|·•]\\s*|\\s+)" date-subpattern "(?:\\s*[-–—|·•]\\s*|\\s+)" author-subpattern "$")))

(def ^:private trailing-date-re
  (re-pattern (str "(?:\\s*[-–—|·•]\\s*|\\s+)" date-subpattern "$")))

(def ^:private prose-context-words
  #{"on" "in" "by" "from" "since" "until" "before" "after" "of" "for" "to" "at" "around" "during"
    "the" "a" "an" "our" "my" "your" "this" "that" "these" "those"
    "how" "why" "when" "where" "what" "who" "which"})

(defn- strip-trailing-if-not-prose [s re]
  (let [matcher (re-matcher re s)]
    (if (.find matcher)
      (let [prefix (string/trim (subs s 0 (.start matcher)))
            last-word (some-> (re-find #"\S+$" prefix) string/lower-case)]
        (if (or (string/blank? prefix)
                (prose-context-words last-word))
          s
          prefix))
      s)))

(defn strip-edge-dates
  "Strip leading or trailing dates (and optional trailing author after a date) from a title string."
  [s]
  (when (string? s)
    (let [trimmed (string/trim s)]
      (if (re-matches whole-date-re trimmed)
        ""
        (-> trimmed
            (string/replace leading-date-re "")
            (strip-trailing-if-not-prose trailing-date-author-re)
            (strip-trailing-if-not-prose trailing-date-re)
            string/trim)))))

(defn str->date* [s format]
  (try
    (jt/local-date format s)
    (catch Exception _ nil)))

(defn str->date
  "Try multiple date format on a string until it match a date"
  [s]
  (some #(when (str->date* s %) (str->date* s %))
        common-format))

;; TODO find the format that work better for the list of date candidate and reparse all with it

(def zoneid-utc (ZoneId/of "UTC"))

(defn- local-date->instant
  "Converts a LocalDate to a instant using UTC"
  [ld]
  (-> ld
      (.atStartOfDay zoneid-utc)
      (.toInstant)))

(defn local-date->date [ld]
  (-> ld
      local-date->instant
      java.util.Date/from))
