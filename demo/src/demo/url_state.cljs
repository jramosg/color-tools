(ns demo.url-state
  (:require [clojure.string :as str]))

(def storage-key "color-tools-state-draft")

(def ^:private valid-formats #{"hex" "rgba"})
(def ^:private valid-converter-formats
  #{"auto" "hex" "rgb" "rgba" "hsl" "hsv" "oklab" "oklch"})
(def ^:private valid-gradient-spaces #{"rgb" "hsl" "hsv"})
(def ^:private valid-theme-modes #{"light" "dark"})
(def ^:private valid-theme-levels #{"aa" "aa-large" "aaa"})
(def ^:private valid-palette-strategies
  #{"analogous" "monochromatic" "triadic" "tetradic"
    "split-complementary" "random"})

(def ^:private max-palette-colors 12)
(def ^:private max-converter-input-length 200)

(defn normalize-hex
  "Validate and normalize a 6-digit (or 3-digit) hex color string with optional
   leading `#` to lowercase `#rrggbb`. Returns nil if invalid."
  [v]
  (when (string? v)
    (let [trimmed (str/trim v)
          raw (if (str/starts-with? trimmed "#")
                (subs trimmed 1)
                trimmed)]
      (cond
        (re-matches #"[0-9a-fA-F]{6}" raw)
        (str "#" (str/lower-case raw))

        (re-matches #"[0-9a-fA-F]{3}" raw)
        (let [[r g b] (str/lower-case raw)]
          (str "#" r r g g b b))

        :else nil))))

(defn hex->param
  "Strip leading `#` and lowercase a hex color for compact URL params."
  [hex]
  (let [s (str/lower-case (str hex))]
    (if (str/starts-with? s "#")
      (subs s 1)
      s)))

(defn parse-int-in-range
  "Parse an integer from a number or string and ensure it is within [min-val max-val]."
  [v min-val max-val]
  (let [n (cond
            (and (number? v) (js/Number.isInteger v)) v
            (and (string? v) (re-matches #"-?\d+" (str/trim v)))
            (js/parseInt (str/trim v) 10)
            :else nil)]
    (when (and (number? n) (<= min-val n max-val))
      n)))

(defn parse-enum
  "Validate that v is a string belonging to the allowed set."
  [v allowed]
  (when (string? v)
    (let [s (str/lower-case (str/trim v))]
      (when (contains? allowed s)
        s))))

(defn parse-palette-param
  "Parse a hyphen-delimited hex list (e.g. `264653-2a9d8f-e9c46a`) into a
   non-empty vector of normalized `#rrggbb` strings (up to 12)."
  [s]
  (when (and (string? s) (not (str/blank? s)))
    (let [colors (->> (str/split (str/trim s) #"-")
                      (keep normalize-hex)
                      (take max-palette-colors)
                      vec)]
      (when (seq colors)
        colors))))

(defn palette->param [colors]
  (str/join "-" (map hex->param colors)))

(defn- sanitize-colors-seq [xs]
  (when (sequential? xs)
    (let [colors (->> xs
                      (keep normalize-hex)
                      (take max-palette-colors)
                      vec)]
      (when (seq colors)
        colors))))

(defn- assoc-if-some [m k v]
  (if (some? v) (assoc m k v) m))

(defn sanitize-draft
  "Validate a raw map decoded from localStorage JSON and merge valid fields
   over `defaults`."
  [raw defaults build-palette-fn]
  (if-not (map? raw)
    defaults
    (let [conv-raw (:converter raw)
          conv-input (when (and (map? conv-raw)
                                (string? (:input conv-raw))
                                (<= (count (:input conv-raw)) max-converter-input-length))
                       (:input conv-raw))
          conv-fmt (when (map? conv-raw)
                     (parse-enum (:format conv-raw) valid-converter-formats))

          blend-raw (:blend raw)
          tst-raw (:tst raw)
          grad-raw (:gradient raw)
          alpha-raw (:alpha raw)
          delta-raw (:delta raw)
          kelvin-raw (:kelvin raw)
          theme-raw (:theme-generator raw)
          contrast-raw (:contrast raw)
          harmony-raw (:harmony raw)
          pal-raw (:palette raw)

          pal-default (:palette defaults)
          pal-base (when (map? pal-raw) (normalize-hex (:base pal-raw)))
          pal-strat (when (map? pal-raw)
                      (parse-enum (:strategy pal-raw) valid-palette-strategies))
          pal-count (when (map? pal-raw)
                      (parse-int-in-range (:count pal-raw) 3 12))
          pal-colors (when (map? pal-raw)
                       (sanitize-colors-seq (:colors pal-raw)))
          pal-merged (-> pal-default
                         (assoc-if-some :base pal-base)
                         (assoc-if-some :strategy pal-strat)
                         (assoc-if-some :count pal-count))
          pal-final (cond
                      pal-colors (assoc pal-merged :colors pal-colors)
                      (or pal-base pal-strat pal-count)
                      (assoc pal-merged :colors (build-palette-fn pal-merged))
                      :else pal-default)]
      (-> defaults
          (assoc-if-some :format (parse-enum (:format raw) valid-formats))
          (assoc-if-some :color-picker (normalize-hex (:color-picker raw)))
          (update :converter
                  #(-> %
                       (assoc-if-some :input conv-input)
                       (assoc-if-some :format conv-fmt)))
          (update :blend
                  #(if (map? blend-raw)
                     (-> %
                         (assoc-if-some :base (normalize-hex (:base blend-raw)))
                         (assoc-if-some :overlay (normalize-hex (:overlay blend-raw))))
                     %))
          (update :tst
                  #(if (map? tst-raw)
                     (assoc-if-some % :base (normalize-hex (:base tst-raw)))
                     %))
          (update :gradient
                  #(if (map? grad-raw)
                     (-> %
                         (assoc-if-some :start (normalize-hex (:start grad-raw)))
                         (assoc-if-some :end (normalize-hex (:end grad-raw)))
                         (assoc-if-some :steps (parse-int-in-range (:steps grad-raw) 3 20))
                         (assoc-if-some :space (parse-enum (:space grad-raw) valid-gradient-spaces)))
                     %))
          (update :alpha
                  #(if (map? alpha-raw)
                     (-> %
                         (assoc-if-some :base (normalize-hex (:base alpha-raw)))
                         (assoc-if-some :overlay (normalize-hex (:overlay alpha-raw)))
                         (assoc-if-some :alpha-base (parse-int-in-range (:alpha-base alpha-raw) 0 100))
                         (assoc-if-some :alpha-overlay (parse-int-in-range (:alpha-overlay alpha-raw) 0 100)))
                     %))
          (update :delta
                  #(if (map? delta-raw)
                     (-> %
                         (assoc-if-some :color1 (normalize-hex (:color1 delta-raw)))
                         (assoc-if-some :color2 (normalize-hex (:color2 delta-raw))))
                     %))
          (update :kelvin
                  #(if (map? kelvin-raw)
                     (assoc-if-some % :temp (parse-int-in-range (:temp kelvin-raw) 1000 15000))
                     %))
          (update :theme-generator
                  #(if (map? theme-raw)
                     (-> %
                         (assoc-if-some :base (normalize-hex (:base theme-raw)))
                         (assoc-if-some :mode (parse-enum (:mode theme-raw) valid-theme-modes))
                         (assoc-if-some :level (parse-enum (:level theme-raw) valid-theme-levels)))
                     %))
          (update :contrast
                  #(if (map? contrast-raw)
                     (-> %
                         (assoc-if-some :bg (normalize-hex (:bg contrast-raw)))
                         (assoc-if-some :fg (normalize-hex (:fg contrast-raw))))
                     %))
          (update :harmony
                  #(if (map? harmony-raw)
                     (assoc-if-some % :base (normalize-hex (:base harmony-raw)))
                     %))
          (assoc :palette pal-final)))))

(defn apply-query-params
  "Parse URL query parameters from `search` (e.g. `window.location.search`)
   and override matching fields on `base-state`. Invalid params are ignored."
  [base-state search build-palette-fn]
  (if (or (not (string? search)) (str/blank? search))
    base-state
    (let [params (js/URLSearchParams. search)
          get-p (fn [k] (.get params k))

          base-color (normalize-hex (get-p "base"))
          fmt (parse-enum (get-p "fmt") valid-formats)
          bg (normalize-hex (get-p "bg"))
          fg (normalize-hex (get-p "fg"))
          gstart (normalize-hex (get-p "gstart"))
          gend (normalize-hex (get-p "gend"))
          gsteps (parse-int-in-range (get-p "gsteps") 3 20)
          gspace (parse-enum (get-p "gspace") valid-gradient-spaces)
          tbase (normalize-hex (get-p "tbase"))
          tmode (parse-enum (get-p "tmode") valid-theme-modes)
          tlevel (parse-enum (get-p "tlevel") valid-theme-levels)

          pal-colors (parse-palette-param (get-p "pal"))
          pbase (normalize-hex (get-p "pbase"))
          pstrat (parse-enum (get-p "pstrat") valid-palette-strategies)
          pcount (parse-int-in-range (get-p "pcount") 3 12)

          palette-updated
          (cond
            pal-colors
            (-> (:palette base-state)
                (assoc :colors pal-colors)
                (assoc :base (or pbase (first pal-colors)))
                (assoc :count (or pcount (max 3 (min 12 (count pal-colors)))))
                (assoc-if-some :strategy pstrat))

            (or pbase pstrat pcount)
            (let [next-pal (-> (:palette base-state)
                               (assoc-if-some :base pbase)
                               (assoc-if-some :strategy pstrat)
                               (assoc-if-some :count pcount))]
              (assoc next-pal :colors (build-palette-fn next-pal)))

            :else (:palette base-state))]
      (-> base-state
          (assoc-if-some :color-picker base-color)
          (assoc-if-some :format fmt)
          (update :contrast #(-> % (assoc-if-some :bg bg) (assoc-if-some :fg fg)))
          (update :gradient #(-> %
                                 (assoc-if-some :start gstart)
                                 (assoc-if-some :end gend)
                                 (assoc-if-some :steps gsteps)
                                 (assoc-if-some :space gspace)))
          (update :theme-generator #(-> %
                                        (assoc-if-some :base tbase)
                                        (assoc-if-some :mode tmode)
                                        (assoc-if-some :level tlevel)))
          (assoc :palette palette-updated)))))

(defn load-draft
  "Read and validate the saved localStorage draft, returning `defaults` on
   missing/corrupted data or storage errors."
  [defaults build-palette-fn]
  (try
    (if-let [raw-str (.getItem js/localStorage storage-key)]
      (let [parsed (js->clj (js/JSON.parse raw-str) :keywordize-keys true)]
        (sanitize-draft parsed defaults build-palette-fn))
      defaults)
    (catch :default _
      defaults)))

(defn save-draft!
  "Persist the full state map as JSON in localStorage."
  [st]
  (try
    (.setItem js/localStorage storage-key (js/JSON.stringify (clj->js st)))
    (catch :default _
      nil)))

(defn clear-draft!
  "Remove the saved state draft from localStorage."
  []
  (try
    (.removeItem js/localStorage storage-key)
    (catch :default _
      nil)))

(defn load-initial-state
  "Hydrate initial app state by merging localStorage draft over defaults,
   then overriding with URL query parameters."
  [defaults build-palette-fn]
  (let [draft (load-draft defaults build-palette-fn)
        search (try
                 (.-search js/window.location)
                 (catch :default _ ""))]
    (apply-query-params draft search build-palette-fn)))

(defn state->query-string
  "Encode non-default core workflow parameters into a query string (including
   leading `?`), or empty string when all encoded values match defaults."
  [st defaults]
  (let [params (js/URLSearchParams.)
        set-if-changed (fn [k cur def-val fmt-fn]
                         (when (and (some? cur) (not= cur def-val))
                           (.set params k (fmt-fn cur))))]
    (set-if-changed "base" (:color-picker st) (:color-picker defaults) hex->param)
    (set-if-changed "fmt" (:format st) (:format defaults) str)
    (set-if-changed "bg" (get-in st [:contrast :bg]) (get-in defaults [:contrast :bg]) hex->param)
    (set-if-changed "fg" (get-in st [:contrast :fg]) (get-in defaults [:contrast :fg]) hex->param)
    (set-if-changed "gstart" (get-in st [:gradient :start]) (get-in defaults [:gradient :start]) hex->param)
    (set-if-changed "gend" (get-in st [:gradient :end]) (get-in defaults [:gradient :end]) hex->param)
    (set-if-changed "gsteps" (get-in st [:gradient :steps]) (get-in defaults [:gradient :steps]) str)
    (set-if-changed "gspace" (get-in st [:gradient :space]) (get-in defaults [:gradient :space]) str)
    (set-if-changed "tbase" (get-in st [:theme-generator :base]) (get-in defaults [:theme-generator :base]) hex->param)
    (set-if-changed "tmode" (get-in st [:theme-generator :mode]) (get-in defaults [:theme-generator :mode]) str)
    (set-if-changed "tlevel" (get-in st [:theme-generator :level]) (get-in defaults [:theme-generator :level]) str)
    (let [pal-cur (:palette st)
          pal-def (:palette defaults)]
      (when (and (seq (:colors pal-cur))
                 (not= (:colors pal-cur) (:colors pal-def)))
        (.set params "pal" (palette->param (:colors pal-cur))))
      (set-if-changed "pbase" (:base pal-cur) (:base pal-def) hex->param)
      (set-if-changed "pstrat" (:strategy pal-cur) (:strategy pal-def) str)
      (set-if-changed "pcount" (:count pal-cur) (:count pal-def) str))
    (let [qs (.toString params)]
      (if (str/blank? qs) "" (str "?" qs)))))

(defn build-share-url
  "Build a focused share URL containing only the target tool's parameters and
   its section hash anchor."
  [tool st defaults]
  (let [origin (.-origin js/window.location)
        pathname (.-pathname js/window.location)
        params (js/URLSearchParams.)
        anchor (case tool
                 :picker "#picker"
                 :theme "#theme"
                 :contrast "#contrast"
                 :palette "#palette"
                 :gradient "#gradient"
                 "")]
    (case tool
      :picker
      (do
        (.set params "base" (hex->param (:color-picker st)))
        (when (not= (:format st) (:format defaults))
          (.set params "fmt" (:format st))))

      :theme
      (let [{:keys [base mode level]} (:theme-generator st)
            def-theme (:theme-generator defaults)]
        (.set params "tbase" (hex->param base))
        (when (not= mode (:mode def-theme))
          (.set params "tmode" mode))
        (when (not= level (:level def-theme))
          (.set params "tlevel" level)))

      :contrast
      (let [{:keys [bg fg]} (:contrast st)]
        (.set params "bg" (hex->param bg))
        (.set params "fg" (hex->param fg)))

      :palette
      (let [{:keys [base strategy count colors]} (:palette st)
            def-pal (:palette defaults)]
        (when (seq colors)
          (.set params "pal" (palette->param colors)))
        (when (and base (not= base (first colors)))
          (.set params "pbase" (hex->param base)))
        (when (not= strategy (:strategy def-pal))
          (.set params "pstrat" strategy))
        (when (and count (not= count (clojure.core/count colors)))
          (.set params "pcount" (str count))))

      :gradient
      (let [{:keys [start end steps space]} (:gradient st)
            def-grad (:gradient defaults)]
        (.set params "gstart" (hex->param start))
        (.set params "gend" (hex->param end))
        (when (not= steps (:steps def-grad))
          (.set params "gsteps" (str steps)))
        (when (not= space (:space def-grad))
          (.set params "gspace" space)))

      nil)
    (let [qs (.toString params)]
      (str origin pathname (when-not (str/blank? qs) (str "?" qs)) anchor))))

(defonce ^:private url-debounce-timer (atom nil))

(defn cancel-pending-url-sync! []
  (when-let [t @url-debounce-timer]
    (js/clearTimeout t)
    (reset! url-debounce-timer nil)))

(defn replace-url!
  "Update the browser address bar query string via replaceState while
   preserving pathname and hash."
  [query-string]
  (try
    (let [pathname (.-pathname js/window.location)
          hash (.-hash js/window.location)
          next-url (str pathname query-string hash)]
      (.replaceState js/window.history nil "" next-url))
    (catch :default _
      nil)))

(defn clear-url-query!
  "Remove query parameters from the browser address bar via replaceState."
  []
  (cancel-pending-url-sync!)
  (try
    (.replaceState js/window.history nil "" (.-pathname js/window.location))
    (catch :default _
      nil)))

(defn schedule-url-sync!
  "Debounce updating the browser URL query string via replaceState."
  [st defaults delay-ms]
  (cancel-pending-url-sync!)
  (reset! url-debounce-timer
          (js/setTimeout
           (fn []
             (reset! url-debounce-timer nil)
             (replace-url! (state->query-string st defaults)))
           delay-ms)))

(defn scroll-to-hash!
  "Scroll to the section matching window.location.hash if present in the DOM."
  []
  (try
    (let [hash (.-hash js/window.location)]
      (when (and (string? hash) (> (count hash) 1))
        (when-let [el (.getElementById js/document (subs hash 1))]
          (.scrollIntoView el #js {:behavior "instant" :block "start"}))))
    (catch :default _
      nil)))
