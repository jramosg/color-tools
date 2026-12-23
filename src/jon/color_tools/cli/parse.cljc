(ns jon.color-tools.cli.parse
  "Turns command-line strings into colors and numbers, and rejects bad
   input with a message the user can act on."
  (:require
   [clojure.string :as str]
   [jon.color-tools :as ct]))

(defn usage-error
  "An exception for input the user can fix. The CLI prints its message and
   hint instead of a stack trace."
  ([message] (usage-error message nil))
  ([message hint]
   (ex-info message {:type ::usage :hint hint})))

(defn usage-error? [e]
  (= ::usage (:type (ex-data e))))

(def color-forms
  "The accepted color notations, as lines of help text."
  ["'#3498db', 3498db, '#fff', '#3498db80' or a name such as navy"
   "'rgb(52,152,219)', 'rgba(52,152,219,0.5)' or 52,152,219"
   "'hsl(204,70%,53%)' or 'hsv(204,76%,86%)'"
   "'oklab(0.65 -0.06 -0.11)' or 'oklch(0.65 0.13 243)'"
   "a temperature such as 6500k"])

(def color-hint
  (str "Accepted colors:\n"
       (str/join (map #(str "  " % "\n") color-forms))
       "Quote colors: # and () mean something to the shell."))

;; =============================================================================
;; Numbers
;; =============================================================================

(def ^:private number-pattern
  "[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?")

(def ^:private number-re (re-pattern number-pattern))

(def ^:private component-re
  (re-pattern (str "(" number-pattern ")(%|deg|°)?")))

(defn- finite-number [s]
  (let [n (when (re-matches number-re s) (parse-double s))]
    (when (and n (not (infinite? n)))
      n)))

(defn parse-number
  "Parse `s` as a finite number, of at least `low` when given. `label`
   names the value in the error."
  ([label s] (parse-number label nil s))
  ([label low s]
   (let [n (finite-number (str/trim s))]
     (cond
       (nil? n)
       (throw (usage-error (str label " must be a number, got " (pr-str s))))

       (and low (< n low))
       (throw (usage-error
               (str label " must be at least " low ", got " (pr-str s))))

       :else n))))

(defn parse-choice
  "Parse one of `choices`, a sequence of keywords, ignoring case."
  [label choices s]
  (let [choice (keyword (str/lower-case (str/trim s)))]
    (if (some #{choice} choices)
      choice
      (throw (usage-error
              (str label " must be one of " (str/join ", " (map name choices))
                   "; got " (pr-str s)))))))

(defn parse-fraction
  "Parse a fraction from 0 to 1. Also accepts a percentage such as 20%."
  [label s]
  (let [text (str/trim s)
        percent? (str/ends-with? text "%")
        n (finite-number (cond-> text
                           percent? (subs 0 (dec (count text)))))
        value (cond-> n (and n percent?) (/ 100.0))]
    (if (and value (<= 0 value 1))
      value
      (throw (usage-error
              (str label " must be from 0 to 1, or 0% to 100%, got "
                   (pr-str s)))))))

(defn parse-integer
  "Parse an integer from `low` to `high`. `high` may be nil for no limit."
  [label low high s]
  (let [n (parse-long (str/trim s))]
    (if (and n (<= low n) (or (nil? high) (<= n high)))
      n
      (throw (usage-error
              (str label " must be a whole number"
                   (if high
                     (str " from " low " to " high)
                     (str " of at least " low))
                   ", got " (pr-str s)))))))

(defn- kelvin-range? [n]
  (<= 1000 n 40000))

(defn parse-kelvin
  "Parse a color temperature from 1000 to 40000, with or without a k."
  [label s]
  (let [trimmed (str/trim s)
        num-str (if (or (str/ends-with? trimmed "k")
                        (str/ends-with? trimmed "K"))
                  (str/trimr (subs trimmed 0 (dec (count trimmed))))
                  trimmed)
        n (finite-number num-str)]
    (if (some-> n kelvin-range?)
      n
      (throw (usage-error
              (str label " must be from 1000 to 40000 kelvin, got "
                   (pr-str s)))))))

;; =============================================================================
;; Colors
;; =============================================================================

(def ^:private components-re
  "Three numbers and an optional alpha. Numbers are separated by commas or
   spaces; the alpha may also follow a slash, as in CSS."
  (let [component (str "(" number-pattern "(?:%|deg|°)?)")
        separator "(?:\\s*,\\s*|\\s+)"
        alpha-separator "(?:\\s*[,/]\\s*|\\s+)"]
    (re-pattern (str "^" component separator component separator component
                     "(?:" alpha-separator component ")?$"))))

(defn- components
  "Split the inside of rgb(...) and friends into numbers with their units:
   three, or four with an alpha. Returns nil for anything else, including
   stray separators and numbers too large to represent."
  [body]
  (when-let [[_ & parts] (re-matches components-re (str/trim body))]
    (let [parsed (for [part parts :when part]
                   (let [[_ n unit] (re-matches component-re part)]
                     {:n (parse-double n) :unit unit}))]
      (when-not (some #(infinite? (:n %)) parsed)
        (vec parsed)))))

(def ^:private plain #{nil "%"})
(def ^:private angle #{nil "deg" "°"})

(def ^:private units
  "The units each component of a notation accepts. An alpha, when there is
   one, is a plain number or a percentage."
  {:rgb [plain plain plain]
   :hsl [angle plain plain]
   :hsv [angle plain plain]
   :oklab [plain plain plain]
   :oklch [plain plain angle]})

(defn- unit-error
  "A message when a component of `comps` has a unit `fmt` does not take,
   such as degrees in rgb()."
  [fmt comps]
  (some (fn [[{:keys [unit]} allowed]]
          (when-not (contains? allowed unit)
            (str unit " is not a unit for this part of " (name fmt) "()")))
        (map vector comps (conj (units fmt) plain))))

(defn- scaled
  "The number in a component. A percentage counts against `full`."
  [{:keys [n unit]} full]
  (if (= "%" unit)
    (/ (* n full) 100.0)
    n))

(defn- alpha-of [component]
  (some-> component (scaled 1)))

(defn- valid-alpha? [alpha]
  (or (nil? alpha) (<= 0 alpha 1)))

(defn- apply-alpha [color alpha]
  (cond-> color
    (some? alpha) (assoc :a (double alpha))))

(defn- channel
  "The fractional channel a component stands for, or nil out of range."
  [component]
  (let [n (scaled component 255)]
    (when (<= 0 n 255)
      (cond-> n
        (== n (Math/floor n)) int))))

(defn- rgb-color [[r g b a]]
  (let [rgb (mapv channel [r g b])
        alpha (alpha-of a)]
    (cond
      (some nil? rgb)
      {:error "rgb channels must be from 0 to 255"}

      (not (valid-alpha? alpha))
      {:error "alpha must be from 0 to 1"}

      :else
      {:format (if alpha :rgba :rgb)
       :color (apply-alpha (ct/color rgb {:full-precision? true}) alpha)})))

(defn- hue-color
  "Build a color from hsl or hsv components. Hue wraps around 360."
  [fmt valid? from-vec [h s x a]]
  (let [coords [(mod (:n h) 360) (:n s) (:n x)]
        alpha (alpha-of a)]
    (cond
      (not (valid? coords))
      {:error (str (name fmt) " saturation and "
                   (if (= :hsl fmt) "lightness" "value")
                   " must be from 0 to 100")}

      (not (valid-alpha? alpha))
      {:error "alpha must be from 0 to 1"}

      :else
      {:format fmt
       :color (apply-alpha
               (ct/color (from-vec coords {:full-precision? true})
                         {:full-precision? true})
               alpha)})))

(defn- oklab-rgb [oklab]
  (let [rgb (ct/oklab->rgb oklab)]
    (when (some #(or (NaN? %) (infinite? %)) rgb)
      (throw (ex-info "Oklab coordinates are too large to convert"
                      {:type ::overflow})))
    rgb))

(defn- oklab-color
  "Keep native coordinates as :source and an sRGB projection as :color.
   :in-gamut? records whether the projection had to be clamped."
  [fmt oklab alpha]
  (if (valid-alpha? alpha)
    {:format fmt
     :oklab oklab
     :source (apply ct/oklab (conj oklab (or alpha 1.0)))
     :in-gamut? (ct/in-gamut? oklab)
     :color (apply-alpha
             (ct/color (ct/clamp-rgb (oklab-rgb oklab))
                       {:full-precision? true})
             alpha)}
    {:error "alpha must be from 0 to 1"}))

(def ^:private function-formats
  {"rgb" :rgb "rgba" :rgb
   "hsl" :hsl "hsla" :hsl
   "hsv" :hsv "hsb" :hsv
   "oklab" :oklab
   "oklch" :oklch})

(defn- function-color
  "Parse functional notation such as hsl(204, 70%, 53%)."
  [s]
  (when-let [[_ fn-name body] (re-matches #"(?i)([a-z]+)\s*\((.*)\)" s)]
    (let [comps (components body)
          fn-name (str/lower-case fn-name)
          fmt (function-formats fn-name)]
      (cond
        (nil? fmt)
        {:error (str "unknown color function " fn-name "()")}

        (nil? comps)
        {:error (str fn-name "() takes 3 numbers and an optional alpha")}

        (unit-error fmt comps)
        {:error (unit-error fmt comps)}

        :else
        (case fmt
          :rgb (rgb-color comps)
          :hsl (hue-color :hsl ct/valid-hsl? ct/hsl->rgb comps)
          :hsv (hue-color :hsv ct/valid-hsv? ct/hsv->rgb comps)
          :oklab (let [[l a b alpha] comps]
                   (oklab-color :oklab
                                [(scaled l 1) (scaled a 0.4) (scaled b 0.4)]
                                (alpha-of alpha)))
          :oklch (let [[l c h alpha] comps
                       chroma (scaled c 0.4)]
                   (if (neg? chroma)
                     {:error "oklch chroma must not be negative"}
                     (oklab-color :oklch
                                  (ct/oklch->oklab
                                   [(scaled l 1) chroma (:n h)])
                                  (alpha-of alpha)))))))))

(defn- library-color
  "Colors the library parses itself: hex and names. rgb() goes through
   function-color, which checks the range of each channel."
  [s]
  (cond
    (ct/valid-hex? s)
    {:format :hex :color (ct/color-from-hex s)}

    (ct/name->hex s)
    {:format :name :color (ct/color-from-hex (ct/name->hex s))}))

(defn- alpha-hex-color
  "CSS hex with an alpha channel: #rgba or #rrggbbaa. The # is required,
   so that 4 and 8 digit numbers are not read as colors."
  [s]
  (when-let [[_ digits] (re-matches #"^#([0-9a-fA-F]{8}|[0-9a-fA-F]{4})$" s)]
    (let [short? (= 4 (count digits))
          rgb-length (if short? 3 6)
          alpha (subs digits rgb-length)
          alpha-byte (ct/parse-int (cond->> alpha short? (str alpha)) 16)]
      {:format :hex
       :color (ct/with-alpha (ct/color-from-hex (subs digits 0 rgb-length))
                (/ alpha-byte 255.0))})))

(defn- kelvin-color [s]
  (when-let [[_ n] (re-matches #"(?i)(\d+(?:\.\d+)?)\s*k" s)]
    (let [kelvin (parse-double n)]
      (if (kelvin-range? kelvin)
        {:format :kelvin :color (ct/kelvin->color kelvin)}
        {:error "kelvin must be from 1000 to 40000"}))))

(defn- bare-color
  "Bare channels such as 52,152,219 or 52,152,219,0.5."
  [s]
  (when-let [comps (components s)]
    (if-let [error (unit-error :rgb comps)]
      {:error error}
      (rgb-color comps))))

(defn try-color
  "Parse a color string. Returns a map with :input, :format and :color (a
   Color record), or with :input and :error when it isn't a color. Oklab
   and OKLCh input also carries :oklab and :in-gamut?."
  [input]
  (let [s (str/trim input)]
    (try
      (assoc (or (library-color s)
                 (alpha-hex-color s)
                 (kelvin-color s)
                 (function-color s)
                 (bare-color s)
                 {:error "not a color"})
             :input input)
      (catch #?(:clj clojure.lang.ExceptionInfo :cljs :default) e
        (if (= ::overflow (:type (ex-data e)))
          {:input input :error (ex-message e)}
          (throw e))))))

(defn parse-color
  "Like try-color, but throws a usage error for input that isn't a color."
  [input]
  (let [{:keys [error] :as parsed} (try-color input)]
    (if error
      (throw (usage-error (str "invalid color " (pr-str input) ": " error)
                          color-hint))
      parsed)))
