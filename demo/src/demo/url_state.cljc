(ns demo.url-state
  (:require
   [clojure.string :as str]
   [jon.color-tools :as color]))

(def default-color "#3498db")
(def default-converter-input "rgb(52, 152, 219)")

(def valid-display-formats #{"hex" "rgba"})
(def valid-converter-formats #{"auto" "hex" "rgb" "rgba" "hsl" "hsv" "oklab" "oklch"})
(def valid-gradient-spaces #{"rgb" "hsl" "hsv"})
(def valid-theme-modes #{"light" "dark"})
(def valid-theme-levels #{"aa" "aa-large" "aaa"})
(def valid-palette-strategies
  #{"analogous" "monochromatic" "triadic" "tetradic" "split-complementary" "random"})

(defn- palette-hex [c]
  (if (string? c) c (color/->hex c)))

(defn build-palette
  "Generate a vector of hex color strings for a palette configuration."
  [{:keys [base strategy count]}]
  (mapv palette-hex
        (color/generate-palette (keyword strategy) base {:count count :angle 30})))

(defn with-palette-colors
  "Return palette map with freshly generated :colors."
  [palette]
  (assoc palette :colors (build-palette palette)))

(defn default-state
  "Return a fresh map of default values for all 12 demo tools."
  []
  {:format "hex"
   :color-picker default-color
   :converter {:input default-converter-input :format "auto"}
   :blend {:base default-color :overlay "#ff0000"}
   :tst {:base default-color}
   :gradient {:start default-color :end "#0000ff" :steps 10 :space "rgb"}
   :alpha {:base "#ffffff" :overlay default-color :alpha-base 100 :alpha-overlay 50}
   :delta {:color1 "#ff0000" :color2 "#fe0101"}
   :kelvin {:temp 6500}
   :theme-generator {:base default-color :mode "light" :level "aa"}
   :contrast {:bg default-color :fg "#ffffff"}
   :harmony {:base default-color}
   :palette (with-palette-colors {:base default-color :strategy "analogous" :count 6})})

;; =============================================================================
;; Validation & Normalization
;; =============================================================================

(defn normalize-hex
  "Validate a 3- or 6-digit hex color string (with or without leading #) and
   return a canonical lowercase 6-digit #rrggbb string, or nil if invalid."
  [s]
  (when (string? s)
    (let [trimmed (str/trim s)]
      (when (color/valid-hex? trimmed)
        (let [raw (-> trimmed
                      (str/replace #"^#" "")
                      str/lower-case)]
          (if (= 3 (count raw))
            (let [[r g b] raw]
              (str "#" r r g g b b))
            (str "#" raw)))))))

(defn strip-hash
  "Return a lowercase 6-digit hex string without the leading #."
  [hex]
  (-> hex
      (str/replace #"^#" "")
      str/lower-case))

(defn parse-int-in-range
  "Parse an integer (or base-10 integer string) strictly within [min-val, max-val].
   Returns nil if invalid or out of range."
  [v min-val max-val]
  (let [n (cond
            (int? v) v
            (and (number? v) (== v (Math/floor v))) (int v)
            (and (string? v) (re-matches #"^-?\d+$" (str/trim v)))
            (let [parsed #?(:clj (try (Integer/parseInt (str/trim v))
                                      (catch NumberFormatException _ nil))
                            :cljs (let [p (js/parseInt (str/trim v) 10)]
                                    (when (js/Number.isSafeInteger p) p)))]
              parsed)
            :else nil)]
    (when (and (some? n) (<= min-val n max-val))
      n)))

(defn valid-enum
  "Return s if it is a string present in allowed-set, otherwise nil."
  [s allowed-set]
  (when (and (string? s) (contains? allowed-set s))
    s))

(defn parse-palette-param
  "Parse a hyphen-separated hex list such as \"264653-2a9d8f-e9c46a\" into a
   vector of canonical #rrggbb strings. Returns nil if empty, >12 items, or if
   any token is not a valid hex color."
  [s]
  (when (and (string? s) (not (str/blank? s)))
    (let [parts (str/split (str/trim s) #"-")]
      (when (<= 1 (count parts) 12)
        (let [normalized (mapv normalize-hex parts)]
          (when (every? some? normalized)
            normalized))))))

(defn encode-palette-param
  "Encode a collection of hex colors as a hyphenated hex string without #."
  [colors]
  (str/join "-" (map strip-hash colors)))

;; =============================================================================
;; Query String Parsing & Encoding
;; =============================================================================

(defn- decode-uri-component [s]
  #?(:clj (try (java.net.URLDecoder/decode s "UTF-8")
               (catch Exception _ s))
     :cljs (try (js/decodeURIComponent (str/replace s "+" " "))
                (catch :default _ s))))

(defn- encode-uri-component [s]
  #?(:clj (java.net.URLEncoder/encode (str s) "UTF-8")
     :cljs (js/encodeURIComponent (str s))))

(defn parse-query-string
  "Parse a URL query string (with or without leading ?) into a map of string
   keys to string values."
  [search]
  (if (or (nil? search) (str/blank? search))
    {}
    (let [qs (str/replace search #"^\?" "")]
      (if (str/blank? qs)
        {}
        (reduce (fn [acc pair]
                  (if (str/blank? pair)
                    acc
                    (let [[k v] (str/split pair #"=" 2)
                          dk (decode-uri-component k)
                          dv (decode-uri-component (or v ""))]
                      (if (str/blank? dk)
                        acc
                        (assoc acc dk dv)))))
                {}
                (str/split qs #"&"))))))

(defn encode-query-params
  "Encode a sequence of [k v] pairs into a query string (without leading ?).
   Returns \"\" when empty."
  [pairs]
  (if (empty? pairs)
    ""
    (str/join "&"
              (map (fn [[k v]]
                     (str (encode-uri-component k) "=" (encode-uri-component v)))
                   pairs))))

;; =============================================================================
;; Draft Validation (localStorage)
;; =============================================================================

(defn- valid-palette-colors [colors]
  (when (and (sequential? colors) (<= 1 (count colors) 12))
    (let [normalized (mapv normalize-hex colors)]
      (when (every? some? normalized)
        normalized))))

(defn merge-draft
  "Safely merge a raw draft map (e.g. from localStorage JSON) into base-state.
   Every field is validated; invalid or missing fields retain base-state values."
  [base-state draft]
  (if-not (map? draft)
    base-state
    (let [fmt (valid-enum (:format draft) valid-display-formats)
          picker (normalize-hex (:color-picker draft))
          conv (:converter draft)
          conv-input (when (and (map? conv) (string? (:input conv))
                                (<= (count (:input conv)) 200))
                       (:input conv))
          conv-fmt (when (map? conv)
                     (valid-enum (:format conv) valid-converter-formats))
          blend (:blend draft)
          blend-base (when (map? blend) (normalize-hex (:base blend)))
          blend-overlay (when (map? blend) (normalize-hex (:overlay blend)))
          tst (:tst draft)
          tst-base (when (map? tst) (normalize-hex (:base tst)))
          grad (:gradient draft)
          grad-start (when (map? grad) (normalize-hex (:start grad)))
          grad-end (when (map? grad) (normalize-hex (:end grad)))
          grad-steps (when (map? grad) (parse-int-in-range (:steps grad) 3 20))
          grad-space (when (map? grad) (valid-enum (:space grad) valid-gradient-spaces))
          alpha (:alpha draft)
          alpha-base-col (when (map? alpha) (normalize-hex (:base alpha)))
          alpha-overlay-col (when (map? alpha) (normalize-hex (:overlay alpha)))
          alpha-base-op (when (map? alpha) (parse-int-in-range (:alpha-base alpha) 0 100))
          alpha-overlay-op (when (map? alpha) (parse-int-in-range (:alpha-overlay alpha) 0 100))
          delta (:delta draft)
          delta-c1 (when (map? delta) (normalize-hex (:color1 delta)))
          delta-c2 (when (map? delta) (normalize-hex (:color2 delta)))
          kelvin (:kelvin draft)
          kelvin-temp (when (map? kelvin) (parse-int-in-range (:temp kelvin) 1000 15000))
          tg (:theme-generator draft)
          tg-base (when (map? tg) (normalize-hex (:base tg)))
          tg-mode (when (map? tg) (valid-enum (:mode tg) valid-theme-modes))
          tg-level (when (map? tg) (valid-enum (:level tg) valid-theme-levels))
          contrast (:contrast draft)
          contrast-bg (when (map? contrast) (normalize-hex (:bg contrast)))
          contrast-fg (when (map? contrast) (normalize-hex (:fg contrast)))
          harmony (:harmony draft)
          harmony-base (when (map? harmony) (normalize-hex (:base harmony)))
          pal (:palette draft)
          pal-base (when (map? pal) (normalize-hex (:base pal)))
          pal-strat (when (map? pal) (valid-enum (:strategy pal) valid-palette-strategies))
          pal-count (when (map? pal) (parse-int-in-range (:count pal) 3 12))
          pal-colors (when (map? pal) (valid-palette-colors (:colors pal)))
          pal-config-changed? (or pal-base pal-strat pal-count)]
      (cond-> base-state
        fmt (assoc :format fmt)
        picker (assoc :color-picker picker)
        conv-input (assoc-in [:converter :input] conv-input)
        conv-fmt (assoc-in [:converter :format] conv-fmt)
        blend-base (assoc-in [:blend :base] blend-base)
        blend-overlay (assoc-in [:blend :overlay] blend-overlay)
        tst-base (assoc-in [:tst :base] tst-base)
        grad-start (assoc-in [:gradient :start] grad-start)
        grad-end (assoc-in [:gradient :end] grad-end)
        grad-steps (assoc-in [:gradient :steps] grad-steps)
        grad-space (assoc-in [:gradient :space] grad-space)
        alpha-base-col (assoc-in [:alpha :base] alpha-base-col)
        alpha-overlay-col (assoc-in [:alpha :overlay] alpha-overlay-col)
        alpha-base-op (assoc-in [:alpha :alpha-base] alpha-base-op)
        alpha-overlay-op (assoc-in [:alpha :alpha-overlay] alpha-overlay-op)
        delta-c1 (assoc-in [:delta :color1] delta-c1)
        delta-c2 (assoc-in [:delta :color2] delta-c2)
        kelvin-temp (assoc-in [:kelvin :temp] kelvin-temp)
        tg-base (assoc-in [:theme-generator :base] tg-base)
        tg-mode (assoc-in [:theme-generator :mode] tg-mode)
        tg-level (assoc-in [:theme-generator :level] tg-level)
        contrast-bg (assoc-in [:contrast :bg] contrast-bg)
        contrast-fg (assoc-in [:contrast :fg] contrast-fg)
        harmony-base (assoc-in [:harmony :base] harmony-base)
        pal-base (assoc-in [:palette :base] pal-base)
        pal-strat (assoc-in [:palette :strategy] pal-strat)
        pal-count (assoc-in [:palette :count] pal-count)
        pal-colors (assoc-in [:palette :colors] pal-colors)
        (and (nil? pal-colors) pal-config-changed?)
        (update :palette with-palette-colors)))))

;; =============================================================================
;; URL Hydration
;; =============================================================================

(defn merge-query-params
  "Overlay validated URL query parameters (a string->string map) onto state.
   Invalid parameters are ignored silently."
  [state params]
  (if (empty? params)
    state
    (let [base-col (normalize-hex (get params "base"))
          fmt (valid-enum (get params "fmt") valid-display-formats)
          bg (normalize-hex (get params "bg"))
          fg (normalize-hex (get params "fg"))
          pal-colors (parse-palette-param (get params "pal"))
          pbase (normalize-hex (get params "pbase"))
          pstrat (valid-enum (get params "pstrat") valid-palette-strategies)
          pcount (parse-int-in-range (get params "pcount") 3 12)
          gstart (normalize-hex (get params "gstart"))
          gend (normalize-hex (get params "gend"))
          gsteps (parse-int-in-range (get params "gsteps") 3 20)
          gspace (valid-enum (get params "gspace") valid-gradient-spaces)
          tbase (normalize-hex (get params "tbase"))
          tmode (valid-enum (get params "tmode") valid-theme-modes)
          tlevel (valid-enum (get params "tlevel") valid-theme-levels)
          pal-meta-changed? (or pbase pstrat pcount)
          inferred-pcount (when (and pal-colors (nil? pcount)
                                     (<= 3 (count pal-colors) 12))
                            (count pal-colors))]
      (cond-> state
        base-col (assoc :color-picker base-col)
        fmt (assoc :format fmt)
        bg (assoc-in [:contrast :bg] bg)
        fg (assoc-in [:contrast :fg] fg)
        pbase (assoc-in [:palette :base] pbase)
        pstrat (assoc-in [:palette :strategy] pstrat)
        pcount (assoc-in [:palette :count] pcount)
        inferred-pcount (assoc-in [:palette :count] inferred-pcount)
        pal-colors (assoc-in [:palette :colors] pal-colors)
        (and (nil? pal-colors) pal-meta-changed?)
        (update :palette with-palette-colors)
        gstart (assoc-in [:gradient :start] gstart)
        gend (assoc-in [:gradient :end] gend)
        gsteps (assoc-in [:gradient :steps] gsteps)
        gspace (assoc-in [:gradient :space] gspace)
        tbase (assoc-in [:theme-generator :base] tbase)
        tmode (assoc-in [:theme-generator :mode] tmode)
        tlevel (assoc-in [:theme-generator :level] tlevel)))))

(defn hydrate-state
  "Compute the initial app state by merging defaults, an optional localStorage
   draft map, and an optional URL query string. URL query parameters always
   override localStorage values."
  [draft search]
  (-> (default-state)
      (merge-draft draft)
      (merge-query-params (parse-query-string search))))

;; =============================================================================
;; State -> Query Parameters Serialization
;; =============================================================================

(defn state->query-params
  "Return an ordered vector of [key value] pairs for core tool parameters that
   differ from default-state. Default values are omitted."
  ([st] (state->query-params st (default-state)))
  ([st defaults]
   (let [add-if-changed (fn [acc k curr dflt encode-fn]
                          (if (and (some? curr) (not= curr dflt))
                            (conj acc [k (encode-fn curr)])
                            acc))
         hex-eq? (fn [a b] (= (normalize-hex a) (normalize-hex b)))
         add-hex-if-changed (fn [acc k curr dflt]
                              (if (and (normalize-hex curr) (not (hex-eq? curr dflt)))
                                (conj acc [k (strip-hash curr)])
                                acc))
         pal (:palette st)
         dpal (:palette defaults)
         pal-colors (mapv #(or (normalize-hex %) %) (:colors pal))
         dpal-colors (mapv #(or (normalize-hex %) %) (:colors dpal))]
     (-> []
         (add-hex-if-changed "base" (:color-picker st) (:color-picker defaults))
         (add-if-changed "fmt" (:format st) (:format defaults) identity)
         (add-hex-if-changed "bg" (get-in st [:contrast :bg]) (get-in defaults [:contrast :bg]))
         (add-hex-if-changed "fg" (get-in st [:contrast :fg]) (get-in defaults [:contrast :fg]))
         (add-if-changed "pal" pal-colors dpal-colors encode-palette-param)
         (add-hex-if-changed "pbase" (:base pal) (:base dpal))
         (add-if-changed "pstrat" (:strategy pal) (:strategy dpal) identity)
         (add-if-changed "pcount" (:count pal) (:count dpal) str)
         (add-hex-if-changed "gstart" (get-in st [:gradient :start]) (get-in defaults [:gradient :start]))
         (add-hex-if-changed "gend" (get-in st [:gradient :end]) (get-in defaults [:gradient :end]))
         (add-if-changed "gsteps" (get-in st [:gradient :steps]) (get-in defaults [:gradient :steps]) str)
         (add-if-changed "gspace" (get-in st [:gradient :space]) (get-in defaults [:gradient :space]) identity)
         (add-hex-if-changed "tbase" (get-in st [:theme-generator :base]) (get-in defaults [:theme-generator :base]))
         (add-if-changed "tmode" (get-in st [:theme-generator :mode]) (get-in defaults [:theme-generator :mode]) identity)
         (add-if-changed "tlevel" (get-in st [:theme-generator :level]) (get-in defaults [:theme-generator :level]) identity)))))

(defn state->query-string
  "Encode non-default core tool state as a query string without leading ?."
  [st]
  (encode-query-params (state->query-params st)))

;; =============================================================================
;; Focused Tool Share URLs
;; =============================================================================

(defn tool-share-params
  "Return [key value] pairs for a single tool's focused Share Link.
   Always includes the tool's primary color parameter(s) so the shared link
   overrides any recipient localStorage draft, and includes secondary options
   when they differ from defaults."
  ([tool st] (tool-share-params tool st (default-state)))
  ([tool st defaults]
   (case tool
     :picker
     (cond-> [["base" (strip-hash (:color-picker st))]]
       (not= (:format st) (:format defaults))
       (conj ["fmt" (:format st)]))

     :contrast
     [["bg" (strip-hash (get-in st [:contrast :bg]))]
      ["fg" (strip-hash (get-in st [:contrast :fg]))]]

     :palette
     (let [{:keys [base strategy count colors]} (:palette st)
           dpal (:palette defaults)]
       (cond-> []
         (seq colors) (conj ["pal" (encode-palette-param colors)])
         (not= (normalize-hex base) (normalize-hex (:base dpal)))
         (conj ["pbase" (strip-hash base)])
         (not= strategy (:strategy dpal))
         (conj ["pstrat" strategy])
         (and (not= count (:count dpal))
              (not= count (clojure.core/count colors)))
         (conj ["pcount" (str count)])))

     :gradient
     (let [{:keys [start end steps space]} (:gradient st)
           dgrad (:gradient defaults)]
       (cond-> [["gstart" (strip-hash start)]
                ["gend" (strip-hash end)]]
         (not= steps (:steps dgrad)) (conj ["gsteps" (str steps)])
         (not= space (:space dgrad)) (conj ["gspace" space])))

     :theme
     (let [{:keys [base mode level]} (:theme-generator st)
           dtg (:theme-generator defaults)]
       (cond-> [["tbase" (strip-hash base)]]
         (not= mode (:mode dtg)) (conj ["tmode" mode])
         (not= level (:level dtg)) (conj ["tlevel" level])))

     [])))

(defn build-tool-share-url
  "Build a full shareable URL for a specific tool given base-url (origin +
   pathname without query/hash), tool keyword, and state map."
  [base-url tool st]
  (let [qs (encode-query-params (tool-share-params tool st))
        anchor (name tool)]
    (str base-url
         (when-not (str/blank? qs) (str "?" qs))
         "#" anchor)))
