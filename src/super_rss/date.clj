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
       month-names-pattern "\\s++\\d{1,2},?\\s++\\d{4}"
       "|"
       "\\d{1,2}\\s++" month-names-pattern ",?\\s++\\d{4}"
       "|"
       "\\d{4}[-/]\\d{2}[-/]\\d{2}"
       "|"
       "\\d{1,2}/\\d{1,2}/\\d{4}"
       ")"))

(def ^:private domain-subpattern
  ;; Domain attribution with alphabetic TLD (bounded labels to avoid stack overflow or version matches)
  "[\\p{L}\\p{N}][\\p{L}\\p{N}-]{0,62}(?:\\.[\\p{L}\\p{N}-]{1,63}){0,3}\\.[a-zA-Z]{2,24}")

(def ^:private author-subpattern
  (str "(?:"
       domain-subpattern
       "|"
       ;; 1 to 4 capitalized name tokens, allowing 1-2 lowercase name particles (e.g. "van der", "de la")
       "\\p{Lu}[\\p{L}\\p{M}'-]{0,30}\\.?(?:\\s++(?:(?:da|de|del|della|di|du|la|le|van|von|der|den|ter|ten)\\s++){0,2}\\p{Lu}[\\p{L}\\p{M}'-]{0,30}\\.?){0,3}"
       ")"))

(def ^:private sep-pattern
  "(?<!\\s)(\\s*+[-–—|·•]\\s*+|\\s++)")

(def ^:private whole-date-re
  (re-pattern (str "^" date-subpattern "$")))

(def ^:private leading-date-re
  (re-pattern (str "^" date-subpattern "(\\s*+[-–—|·•]\\s*+|\\s++)")))

(def ^:private trailing-date-author-re
  (re-pattern (str sep-pattern date-subpattern sep-pattern "(?:(?i:(by))\\s++)?" author-subpattern "$")))

(def ^:private trailing-date-re
  (re-pattern (str sep-pattern date-subpattern "$")))

(def ^:private ends-with-date-re
  (re-pattern (str "(?:^|\\s)" date-subpattern "$")))

(def ^:private starts-with-date-re
  (re-pattern (str "^" date-subpattern "(?:\\s|$)")))

(def ^:private starts-with-range-date-re
  (re-pattern (str "(?i)^(?:to|through|thru|until|and)\\s++" date-subpattern "(?:\\s|$)")))

(def ^:private prose-context-words
  #{"on" "in" "by" "from" "since" "until" "before" "after" "of" "for" "to" "at" "around" "during"
    "and" "between" "through" "thru"
    "the" "a" "an" "our" "my" "your" "this" "that" "these" "those"
    "how" "why" "when" "where" "what" "who" "which"})

(def ^:private leading-prose-verbs
  #{"was" "is" "were" "are" "will" "has" "had" "can" "could" "would" "should"
    "marked" "changed" "brought" "became" "remains" "begins" "ends"})

(def ^:private title-case-minor-words
  #{"a" "an" "and" "as" "at" "but" "by" "for" "if" "in" "nor" "of" "on" "or" "per" "so" "the" "to" "up" "via" "yet"})

(def ^:private domain-author-re
  (re-pattern (str "^" domain-subpattern "$")))

(defn- single-word? [s]
  (= 1 (count (string/split s #"\s+"))))

(defn- sentence-case-prefix? [prefix]
  (or (boolean (re-find #"[?!.]$" prefix))
      (boolean
       (some (fn [w]
               (let [clean (string/replace w #"^[^\p{L}]++|(?<=[\p{L}])[^\p{L}]++$" "")]
                 (and (seq clean)
                      (Character/isLowerCase ^char (.charAt clean 0))
                      (not (title-case-minor-words clean)))))
             (string/split prefix #"\s+")))))

(defn- explicit-author-attribution? [^java.util.regex.Matcher matcher]
  (let [matched-tail (string/trim (subs (.group matcher 0) (- (.end matcher 2) (.start matcher 0))))]
    (boolean
     (or (re-find #"[-–—|·•]" (.group matcher 1))
         (re-find #"[-–—|·•]" (.group matcher 2))
         (.group matcher 3)
         (re-matches domain-author-re matched-tail)))))

(defn- strip-leading-if-not-prose [s]
  (let [matcher (re-matcher leading-date-re s)]
    (if (.find matcher)
      (let [sep (.group matcher 1)
            rest-str (string/trim (subs s (.end matcher)))
            first-word (some-> (re-find #"\S+" rest-str) string/lower-case)
            has-sep? (boolean (re-find #"[-–—|·•]" sep))]
        (if (or (string/blank? rest-str)
                (re-find starts-with-date-re rest-str)
                (re-find starts-with-range-date-re rest-str)
                (and (not has-sep?)
                     (leading-prose-verbs first-word)))
          s
          rest-str))
      s)))

(defn- strip-trailing-if-not-prose
  ([s re] (strip-trailing-if-not-prose s re false))
  ([s re author-mode?]
   (let [matcher (re-matcher re s)]
     (if (.find matcher)
       (let [prefix (string/trim (subs s 0 (.start matcher)))
             last-word (some-> (re-find #"(?<!\S)\S++$" prefix) string/lower-case)]
         (if (or (string/blank? prefix)
                 (prose-context-words last-word)
                 (re-find ends-with-date-re prefix)
                 (and author-mode?
                      (not (explicit-author-attribution? matcher))
                      (or (single-word? prefix)
                          (not (sentence-case-prefix? prefix)))))
           s
           prefix))
       s))))

(defn strip-edge-dates
  "Strip leading or trailing dates (and optional trailing author after a date) from a title string."
  [s]
  (when (string? s)
    (let [trimmed (string/trim s)]
      (if (re-matches whole-date-re trimmed)
        ""
        (-> trimmed
            strip-leading-if-not-prose
            (strip-trailing-if-not-prose trailing-date-author-re true)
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
