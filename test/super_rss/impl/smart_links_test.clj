(ns super-rss.impl.smart-links-test
  (:require [clojure.java.io :as io]
            [clojure.string :as string]
            [clojure.test :refer [is deftest testing]]
            [super-rss.impl.common-test :as common-test]
            [super-rss.impl.smart-links :as sut]
            [super-rss.impl.flat-smart-links :as flat-sut]
            [super-rss.html :as rss.html]
            [super-rss.test-site :as site]))

(defn- load-html [file-path]
  (slurp (io/resource file-path)))

(defn- html->content-tree [body url]
  (#'rss.html/body->content-tree body url))

(def sample1 (load-html "smart_links/sample1.html"))
(def sample2 (load-html "smart_links/sample2.html"))
(def sample3 (load-html "smart_links/sample3.html"))
(def sample4 (load-html "smart_links/sample4.html"))
(def sample5 (load-html "smart_links/sample5.html"))

(defn- scrape
  "The entries `strategy` finds in the page `body` served at `path`."
  [strategy path body]
  (site/with-site {path body}
    (fn [_] (vec (strategy (str site/url path))))))

(defn- links
  "The paths of `entries`, sorted."
  [entries]
  (sort (map #(string/replace (:link %) site/url "") entries)))

(deftest find-all-links-test
  (is (= ["https://example.com/framework/"
          "https://example.com/company-selected-as-a-venture-atlanta-2023-presenting-company/"
          "https://example.com/company-expands-into-tiruchirappalli-india/"
          "https://example.com/writing-a-simple-mcumgr-client-with-rust/"
          "https://example.com/finding-our-rhythm-a-creative-approach-to-documentation-woes/"
          "https://example.com/company-io-recognized-as-one-of-atlantas-fastest-growing-companies-at-the-2022-atlanta-pacesetter-awards/"
          "https://example.com/a-simple-tool-for-load-testing-stateful-systems-using-clojure/"
          "https://example.com/the-value-of-principles/"
          "https://example.com/how-we-use-react-context-to-customize-our-apps-for-our-clients/"
          "https://example.com/develop-a-digital-key-app-using-company-sdk/"
          "https://example.com/developing-mobile-digital-key-applications-with-clojurescript/"
          "https://example.com/return-of-the-fob/"
          "https://example.com/reversing-sherlock/"
          "https://example.com/betting-the-company-on-clojurescript/"
          "https://example.com/is-1-password-still-1-password-too-many/"]
         (#'sut/find-all-links "https://example.com/" (html->content-tree sample1 "https://example.com/")))
      "Links are found")
  (is (= ["https://example.com/2024-03-15-america-running-out-Elec-big-tech-demand-power.html"
          "https://example.com/2024-03-01-biden-green-tax-credit-plan-gift-china.html"
          "https://example.com/2024-02-19-environmentally-unfriendly-ev-roads-strain-infrastructure.html"
          "https://example.com/2024-02-16-net-zero-pulling-plug-americas-electrical-life-support.html"
          "https://example.com/2024-02-01-states-likely-to-suffer-power-grid-collapse.html"
          "https://example.com/2024-01-26-utility-bills-record-highs-heating-home-luxury.html"
          "https://example.com/2024-01-24-solar-storm-kill-population-year-quaid-warns.html"
          "https://example.com/2024-01-23-sixt-drops-tesla-evs-poor-resale-value.html"
          "https://example.com/2024-01-18-texas-electric-grid-collapse-intense-winter-weather.html"
          "https://example.com/2024-01-12-appeals-court-cancels-bidens-capricious-energy-regulations.html"
          "https://example.com/2024-01-03-scotlands-wind-turbines-using-generators-fossil-fuels.html"
          "https://example.com/2023-12-22-rolls-royce-mini-nuclear-power-plants-ukraine.html"
          "https://example.com/2023-12-19-new-study-charging-electric-vehicle-more-expensive.html"
          "https://example.com/2023-12-13-chinas-4th-generation-nuclear-plant-fully-operational.html"
          "https://example.com/2023-12-11-germany-greens-deforestation-enchanted-forest-wind-turbines.html"
          "https://example.com/2023-12-06-green-energy-shift-disrupts-power-grid-reliability.html"
          "https://example.com/2023-12-04-plug-power-shares-plummet-premarket-trading-ny.html"
          "https://example.com/2023-11-30-ford-resumes-michigan-ev-plant-reduces-capacity.html"
          "https://example.com/2023-11-27-things-you-need-to-prepare-blackouts-emergencies.html"
          "https://example.com/2023-11-21-me-war-becomes-obsolete-once-lenr-allowed.html"
          "https://example.com/2024-03-10-hydrogen-fuel-cells-could-save-ev-industry.html"
          "https://example.com/2024-02-19-putin-is-the-new-climate-change.html"
          "https://example.com/2024-02-18-texas-Elec-grid-demand-winter-storm-uri.html"
          "https://example.com/2024-02-05-heartless-globalists-celebrate-demise-poor-people-collapse.html"
          "https://example.com/2024-01-30-jury-orders-pacificorp-pay-62m-damages-wildfires.html"
          "https://example.com/2024-01-25-nyc-drivers-long-waiting-times-ev-chargers.html"
          "https://example.com/2024-01-23-germanys-Elec-price-doubles-green-nightmare-kicks-in.html"
          "https://example.com/2024-01-18-evs-struggle-with-depleted-batteries-freezing-temperature.html"
          "https://example.com/2024-01-18-623-million-grants-ev-charging-network-construction.html"
          "https://example.com/2024-01-05-uk-homes-left-without-power-storm-henk.html"
          "https://example.com/2024-01-01-just-stop-oil-climate-protesters-billions-die.html"
          "https://example.com/2023-12-20-rosemount-minnesota-15-minute-city-zuckerberg-meta.html"
          "https://example.com/2023-12-15-uae-bill-gates-build-advanced-nuclear-reactors.html"
          "https://example.com/2023-12-11-ev-charging-power-usage-exceeds-280-homes.html"
          "https://example.com/2023-12-10-no-ev-chargers-completed-under-nevi-plan.html"
          "https://example.com/2023-12-06-peter-koenig-west-energy-suicide-globalist-agenda.html"
          "https://example.com/2023-12-04-countries-investing-nuclear-energy-america-languishing-renewables.html"
          "https://example.com/2023-11-29-insiders-warn-dangers-of-going-green-catastrophic.html"
          "https://example.com/2023-11-22-greatest-threats-preppers-in-us-are-facing.html"
          "https://example.com/2023-11-20-charging-stations-use-energy-280-homes-hourly.html"]
         (#'sut/find-all-links "https://example.com/" (html->content-tree sample2 "https://example.com/")))))

(deftest poor-man-rss-html-test
  (testing "urls are prefixed by blog"
    (let [results (scrape sut/poor-man-rss-html "/blog" sample1)]

      (is (= (->> [{:link "https://example.com/a-simple-tool-for-load-testing-stateful-systems-using-clojure/",
                    :title "A simple tool for load testing stateful systems using Clojure",
                    :description "A simple tool for load testing stateful systems using Clojure",
                    :published-date #inst "2022-01-13T00:00:00.000-00:00"}
                   {:link "https://example.com/betting-the-company-on-clojurescript/",
                    :title "Betting the Company on ClojureScript",
                    :description "Betting the Company on ClojureScript",
                    :published-date #inst "2019-02-20T00:00:00.000-00:00"}
                   {:link "https://example.com/company-expands-into-tiruchirappalli-india/",
                    :title "Expanding Horizons and embracing opportunities in Tiruchirappalli, India",
                    :description "Expanding Horizons and embracing opportunities in Tiruchirappalli, India",
                    :published-date #inst "2023-07-22T00:00:00.000-00:00"}
                   {:link
                    "https://example.com/company-io-recognized-as-one-of-atlantas-fastest-growing-companies-at-the-2022-atlanta-pacesetter-awards/",
                    :title
                    "company.com recognized as one of Atlanta's fastest-growing companies at the 2022 Atlanta Pacesetter Awards",
                    :description nil,
                    :published-date #inst "2022-04-29T00:00:00.000-00:00"}
                   {:link "https://example.com/company-selected-as-a-venture-atlanta-2023-presenting-company/",
                    :title "company.com Selected as a Venture Dallas 2023 Presenting Company",
                    :description nil,
                    :published-date #inst "2023-09-14T00:00:00.000-00:00"}
                   {:link "https://example.com/develop-a-digital-key-app-using-company-sdk/",
                    :title "Develop a Digital Key app using company.com",
                    :description nil,
                    :published-date #inst "2021-11-23T00:00:00.000-00:00"}
                   {:link "https://example.com/developing-mobile-digital-key-applications-with-clojurescript/",
                    :title "Developing mobile digital key applications with ClojureScript",
                    :description nil,
                    :published-date #inst "2021-05-20T00:00:00.000-00:00"}
                   {:link "https://example.com/finding-our-rhythm-a-creative-approach-to-documentation-woes/",
                    :title
                    "Finding Our Rhythm - A Creative Approach to Documentation Woes",
                    :description "Finding Our Rhythm - A Creative Approach to Documentation Woes",
                    :published-date #inst "2023-04-24T00:00:00.000-00:00"}
                   ; TODO Ideally it should not be found
                   {:link "https://example.com/framework/", :title "Framework", :description nil, :published-date nil}
                   {:link "https://example.com/how-we-use-react-context-to-customize-our-apps-for-our-clients/",
                    :title "How we use React Context to customize our apps for our clients",
                    :description "How we use React Context to customize our apps for our clients",
                    :published-date #inst "2021-12-07T00:00:00.000-00:00"}
                   {:link "https://example.com/is-1-password-still-1-password-too-many/",
                    :title "Is \"1\" password still \"1\" password too many?",
                    :description "Is \"1\" password still \"1\" password too many?",
                    :published-date #inst "2019-02-18T00:00:00.000-00:00"}
                   {:link "https://example.com/return-of-the-fob/",
                    :title "Return of the fob",
                    :description "Return of the fob",
                    :published-date #inst "2021-03-25T00:00:00.000-00:00"}
                   {:link "https://example.com/reversing-sherlock/",
                    :title "Reversing Sherlock",
                    :description "Reversing Sherlock",
                    :published-date #inst "2020-06-24T00:00:00.000-00:00"}
                   {:link "https://example.com/the-value-of-principles/",
                    :title "The value of principles",
                    :description "The value of principles",
                    :published-date #inst "2021-12-16T00:00:00.000-00:00"}
                   {:link "https://example.com/writing-a-simple-mcumgr-client-with-rust/",
                    :title "Writing a simple mcumgr client with Rust",
                    :description nil,
                    :published-date #inst "2023-05-03T00:00:00.000-00:00"}]
                  (sort-by :link))
             (sort-by :link results)))))
  (testing "handle url without '/'"
    ; FIXME The links are explored in the order of a set, so what is found for an article can
    ; depend on the hostname: the date of the first one is wrong on http://company.com
    (let [results (scrape sut/poor-man-rss-html "/" sample2)
          expected (->> [{:link "https://example.com/2023-11-21-me-war-becomes-obsolete-once-lenr-allowed.html",
                          :title
                          "War in the Middle East will become OBSOLETE once Low Energy Nuclear Reactions are allowed to flourish, providing low-cost energy to the world",
                          :description nil,
                          :published-date #inst "2023-11-21T00:00:00.000-00:00"}
                         {:link "https://example.com/2023-11-27-things-you-need-to-prepare-blackouts-emergencies.html",
                          :title "Things you need to prepare in order to deal with blackouts and emergencies",
                          :description nil,
                          :published-date #inst "2023-11-27T00:00:00.000-00:00"}
                         {:link "https://example.com/2023-11-30-ford-resumes-michigan-ev-plant-reduces-capacity.html",
                          :title "Ford resumes Michigan EV battery plant but reduces production capacity by 40%, drops about 800 jobs",
                          :description nil,
                          :published-date #inst "2023-11-30T00:00:00.000-00:00"}
                         {:link "https://example.com/2023-12-04-plug-power-shares-plummet-premarket-trading-ny.html",
                          :title "Renewable energy company Plug Power’s shares PLUMMET by 30% in premarket trading in New York",
                          :description nil,
                          :published-date #inst "2023-04-12T00:00:00.000-00:00"}
                         {:link "https://example.com/2023-12-06-green-energy-shift-disrupts-power-grid-reliability.html",
                          :title "Insiders warn shifting to green energy could disrupt power grid reliability",
                          :description nil,
                          :published-date #inst "2023-06-12T00:00:00.000-00:00"}
                         {:link "https://example.com/2023-12-06-peter-koenig-west-energy-suicide-globalist-agenda.html",
                          :title "2023 12 06 peter koenig west energy suicide globalist agenda",
                          :description nil,
                          :published-date nil}]
                        (sort-by :link))
          actual (->> results
                      (sort-by :link)
                      (take 6))]
      (is (= expected (sort-by :link actual)))))
  (testing "handle url without the suffix of the root-url being similar to the prefix of the link"
    (let [results (sort-by :link (scrape sut/poor-man-rss-html "/news" sample3))]
      (is (= [{:link "https://example.com/news/autofill-technologies-pre-series-a-funding",
               :title
               "AutoFill Technologies pre-Series A funding",
               :description
               "AutoFill, a Dutch deep tech company specialising in inspection workflow processes for the automotive and rail industries, has secured €2.6 million in pre-series A funding.",
               :published-date #inst "2021-10-28T00:00:00.000-00:00"}
              {:link "https://example.com/news/axelera-launches-seed-round",
               :title
               "Dutch AI semiconductor startup Axelera AI launches with $12 million seed round",
               :description
               "Stealth company incubated by blockchain unicorn Bitfury Group and global nanoelectronics R &D center imec launches with $12 million seed round",
               :published-date #inst "2021-09-15T00:00:00.000-00:00"}
              {:link
               "https://example.com/news/dutch-spatial-ald-company-sparknano-secures-further-funding-to-scale-up-spatial-atomic-layer-deposition-for-energy-applications",
               :title
               "Dutch Spatial-ALD company SparkNano secures further funding to scale-up Spatial Atomic Layer Deposition for energy applications",
               :description
               "SparkNano B.V. announced today that it has closed a funding round of 5.5M EUR. The investment was led by Air Liquide Venture Capital (ALIAD, France) and was supported by Dutch investors Somerset Capital Partners and Invest-NL as well as the existing investors Innovation Industries, the Brabant Development Company (BOM) and TNO.",
               :published-date nil}]
             (take 3 results)))
      (is (= [{:link
               "https://example.com/news/pharrowtech-raises-eu15-million-in-series-a-funding-to-develop-worlds-first-viable-wireless-alternative-for-optical-fiber",
               :title
               "Pharrowtech raises €15 million in Series A funding to develop world 's first viable wireless alternative for optical fiber",
               :description
               "Pharrowtech, a leader in the design and development of millimeter wave (mmWave) hardware and software for next-generation wireless applications, today announces the closure of its €15 million Series A funding round to continue developing next-generation 60 GHz wireless RF transceivers and antenna technology.",
               :published-date #inst "2022-05-12T00:00:00.000-00:00"}
              {:link "https://example.com/news/portfolio-company-phix-enters-next-growth-phase",
               :title
               "Portfolio company PhiX enters next growth phase",
               :description nil,
               :published-date #inst "2022-07-27T00:00:00.000-00:00"}
              {:link "https://example.com/news/protealis-extended-a-round",
               :title
               "Sustainable protein seed start-up Protealis doubles capital upon closing its extended A-round",
               :description
               "The Ghent-based company Protealis, a spin-off from VIB and ILVO, was incorporated earlier this year backed by 6 Mio EUR VC funds. Now, Protealis raised an additional 5.7 Mio EUR in its extended A-round.",
               :published-date nil}]
             (take-last 3 results))
          "All the results are prefix by 'news'"))))

(defn- scrape-sample
  "The path and title of the entries `strategy` finds in a saved page, sorted."
  [strategy base-url path body]
  (site/with-site {(str base-url path) body}
    (fn [_]
      (sort (map (fn [{:keys [link title]}] [(string/replace link base-url "") title])
                 (strategy (str base-url path)))))))

;; Real pages, menus and footers included. They pin what is found today, noise too: a
;; difference is to be looked at, and accepted when it is an improvement
(deftest usertesting-page-test
  (let [expected [["/blog/ai-chatbot-testing" "ai chatbot testing"]
                  ["/blog/ai-customer-journey-testing" "ai customer journey testing"]
                  ["/blog/boost-ad-roi-with-audience-insights" "boost ad roi with audience insights"]
                  ["/blog/boost-return-on-ad-spend" "boost return on ad spend"]
                  ["/blog/build-marketing-roi-before-launch" "build marketing roi before launch"]
                  ["/blog/campaign-optimization-early-insights" "campaign optimization early insights"]
                  ["/blog/commercials-ai-more-reality-less-posturing" "commercials ai more reality less posturing"]
                  ["/blog/how-usertesting-improves-ux-strategy" "how usertesting improves ux strategy"]
                  ["/blog/improve-digital-customer-experience-retail" "improve digital customer experience retail"]
                  ["/blog/marketing-questions-to-ask-and-test" "marketing questions to ask and test"]
                  ["/blog/missing-piece-your-cx-strategy-hint-its-not-more-tech" "missing piece your cx strategy hint its not more tech"]
                  ["/blog/paid-traffic-drop-channel-engagement" "paid traffic drop channel engagement"]
                  ["/blog/pre-launch-vs-ab-testing" "pre launch vs ab testing"]
                  ["/blog/product-velocity-myths-costing-you-time" "product velocity myths costing you time"]
                  ; Noise, from the menu
                  ["/company/newsroom" "Newsroom"]]]
    (doseq [strategy [sut/poor-man-rss-html flat-sut/flat-poor-man-rss-html]]
      (is (= expected (scrape-sample strategy "https://www.usertesting.com" "/blog" sample4))))))

(deftest beehiiv-page-test
  (testing "every article is isolated in its own container, only the flat strategy finds them"
    (is (= [; Noise
            ["/authors" "Michael van Lier"]
            ["/p/bullsh-t-builds-nothing-this-does" "bullsh t builds nothing this does"]
            ["/p/defensible-advantage-still-exist" "defensible advantage still exist"]
            ["/p/europe-s-28th-regime-for-our-tech-future" "europe s 28th regime for our tech future"]
            ["/p/framing-success-it-s-not-luck-it-s-reps-3cf25741f4bdb2b0" "framing success it s not luck it s reps 3cf25741f4bdb2b0"]
            ["/p/missing-link-connecting-tech-leaders" "missing link connecting tech leaders"]
            ["/p/outrageous-prototype-momentum" "outrageous prototype momentum"]
            ["/p/pitch-decks-don-t-build-companies-this-does" "pitch decks don t build companies this does"]
            ["/p/state-studio-dual-residency" "state studio dual residency"]
            ["/p/the-cost-of-innovation-is-plummeting-but-the-stakes-have-never-been-higher"
             "the cost of innovation is plummeting but the stakes have never been higher"]
            ["/p/the-future-belongs-to-those-who-build" "the future belongs to those who build"]
            ["/p/the-math-behind-momentum" "the math behind momentum"]
            ["/p/why-founders-are-choosing-the-studio-model" "why founders are choosing the studio model"]
            ; Noise
            ["/subscribe" "Subscribe now"]]
           (scrape-sample flat-sut/flat-poor-man-rss-html "https://builders-newsletter.beehiiv.com" "/" sample5)))))

(deftest unlinked-title-test
  (testing "a card whose links hold no title, one empty and one \"Read more\", is titled after its URL"
    (let [card (fn [path]
                 (format "<div><div><a href=\"%1$s\" aria-label=\"Read more about it\"> </a>
                          <div><p>AI</p><div>The real title, outside of any link</div>
                          <div><div>A summary of the article</div></div></div>
                          <div><a href=\"%1$s\">Read more</a></div></div></div>" path))
          body (str "<div>" (string/join (map card ["/blog/ai-chatbot-testing" "/blog/pre-launch-testing" "/blog/ad-spend"])) "</div>")]
      (doseq [strategy [sut/poor-man-rss-html flat-sut/flat-poor-man-rss-html]]
        (is (= [["https://example.com/blog/ad-spend" "ad spend"]
                ["https://example.com/blog/ai-chatbot-testing" "ai chatbot testing"]
                ["https://example.com/blog/pre-launch-testing" "pre launch testing"]]
               (sort (map (juxt :link :title) (scrape strategy "/blog" body)))))))))

(deftest load-more-test
  (testing "the button to the next page is not an article, whether its URL or its text says so"
    (doseq [button ["<li><a href=\"/blog?page=1\">All of our articles</a></li>"
                    "<li><a href=\"/blog/everything\">Load more</a></li>"]
            strategy [sut/poor-man-rss-html flat-sut/flat-poor-man-rss-html]]
      (is (= ["/blog/first-article" "/blog/second-article" "/blog/third-article"]
             (links (scrape strategy "/blog"
                            (str "<ul>"
                                 "<li><a href=\"/blog/first-article\">First article</a></li>"
                                 "<li><a href=\"/blog/second-article\">Second article</a></li>"
                                 "<li><a href=\"/blog/third-article\">Third article</a></li>"
                                 button "</ul>"))))
          button))))

(deftest heading-title-test
  (testing "the heading alone is the title, whatever its level"
    (let [card (fn [level]
                 (format "<div><a href=\"/blog/article-level-%1$s\"><span>December 1, 2026</span><h%1$s>Heading of level %1$s</h%1$s><p>Some longer description of the article</p></a></div>"
                         level))
          body (str "<div>" (string/join (map card (range 1 7))) "</div>")]
      (is (= (map #(str "Heading of level " %) (range 1 7))
             (map :title (sort-by :link (scrape sut/poor-man-rss-html "/blog" body)))))))
  (testing "words in separate child nodes of a heading stay separated"
    (doseq [heading ["<h2>Real title<br>second line</h2>"
                     "<h2><span>Real title</span><span>second line</span></h2>"]]
      (let [card (fn [n]
                   (format "<div><a href=\"/blog/article-number-%s\">%s<p>Some longer description</p></a></div>" n heading))
            body (str "<div>" (string/join (map card ["a" "b" "c"])) "</div>")]
        (is (= (repeat 3 "Real title second line")
               (map :title (scrape sut/poor-man-rss-html "/blog" body)))
            heading)))))

;; The parser wraps a body in <html>, so a link right under it is 2 levels below the root
(deftest shallow-link-test
  (let [anchors (fn [n]
                  (string/join (map #(format "<a href=\"/blog/article-number-%s\">Title of article %s</a>" % %)
                                    (range n))))
        entries #(scrape sut/poor-man-rss-html "/" %)]
    (testing "the search for a list stops at the root of the document"
      (is (empty? (entries (anchors 1))))
      (is (empty? (entries (str "<div>" (anchors 2) "</div>")))))
    (testing "a list right under the body is found"
      (is (= 3 (count (entries (anchors 3))))))))

(defn- nested-cards
  "3 articles, each alone in a card, `depth` elements below the list."
  [depth]
  (let [card (fn [n]
               (str (string/join (repeat depth "<div>"))
                    (format "<a href=\"/blog/article-number-%s\"><img src=\"cover.jpg\"></a>" n)
                    (string/join (repeat depth "</div>"))))]
    (str "<main>" (string/join (map card (range 3))) "</main>")))

(deftest find-list-levels-test
  (is (= [3 3 3 3 3 0]
         (map #(count (scrape sut/poor-man-rss-html "/" (nested-cards %))) (range 6)))
      "A list is looked for up to 5 levels above the link"))

(deftest isolated-cards-test
  (testing "articles too far apart to make a list are found one by one, an image link titled after its URL"
    (is (= [["https://example.com/blog/article-number-0" "article number 0"]
            ["https://example.com/blog/article-number-1" "article number 1"]
            ["https://example.com/blog/article-number-2" "article number 2"]]
           (sort (map (juxt :link :title)
                      (scrape flat-sut/flat-poor-man-rss-html "/" (nested-cards 5))))))))

(deftest share-link-test
  (testing "a link to share an article in an app is neither a failure nor the link of the article"
    (doseq [share ["whatsapp://send?text=Hello" "sms:?body=Hello" "mailto:?body=Hello"]
            strategy [sut/poor-man-rss-html flat-sut/flat-poor-man-rss-html]]
      (let [card (fn [path]
                   (format "<li><a href=\"%s\">Title of the article</a> <a href=\"%s\">Share this article</a></li>" path share))
            articles ["/blog/first-article" "/blog/second-article" "/blog/third-article"]]
        (is (= articles
               (links (scrape strategy "/blog" (str "<ul>" (string/join (map card articles)) "</ul>"))))
            share))))
  (testing "a malformed link does not make the whole page fail"
    (doseq [strategy [sut/poor-man-rss-html flat-sut/flat-poor-man-rss-html]]
      (is (= 3 (count (scrape strategy "/" (str (nested-cards 1) "<a href=\"http://[malformed\">Broken</a>"))))))))

(deftest pagination-link?-test
  (testing "by URL"
    (doseq [url common-test/pagination-urls]
      (is (sut/pagination-link? url "Some title") url))
    (doseq [url common-test/article-urls]
      (is (not (sut/pagination-link? url "Some title")) url)))
  (testing "by title"
    (doseq [title ["Next" "Older posts" "2" "Page 2"]]
      (is (sut/pagination-link? "http://a.com/blog/some-article" title) title))
    (is (not (sut/pagination-link? "http://a.com/blog/some-article" nil)))))

(deftest dated-urls-test
  (testing "articles with a date or a number in their URL are found, pagination and archives are not"
    (let [articles ["/blog/10-tips-for-x" "/blog/2024/04/another-post" "/blog/2024/05/my-post"]
          others ["/blog/2024/05/" "/blog/2" "/blog/page/3/" "/blog?page=4"]
          body (str "<ul>"
                    (string/join (map #(format "<li><a href=\"%s\">Title of the page %s</a></li>" % %)
                                      (concat articles others)))
                    "</ul>")]
      (is (= articles (links (scrape sut/poor-man-rss-html "/blog" body))))
      (is (= articles (links (scrape flat-sut/flat-poor-man-rss-html "/blog" body)))))))

(deftest port-is-kept-test
  (testing "links of a site on a non-default port are its own"
    (let [url "http://localhost:3000/"
          body "<ul><li><a href=\"/blog/first-article\">First article</a></li>
                    <li><a href=\"/blog/second-article\">Second article</a></li>
                    <li><a href=\"http://localhost:3000/blog/third-article\">Third article</a></li></ul>"]
      (site/with-site {url body}
        (fn [_]
          (doseq [strategy [sut/poor-man-rss-html flat-sut/flat-poor-man-rss-html]]
            (is (= ["http://localhost:3000/blog/first-article"
                    "http://localhost:3000/blog/second-article"
                    "http://localhost:3000/blog/third-article"]
                   (sort (map :link (strategy url)))))))))))
