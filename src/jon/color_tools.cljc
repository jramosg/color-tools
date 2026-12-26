;; Copyright (c) 2025 Jon Ramos
;; SPDX-License-Identifier: EPL-1.0

   (ns jon.color-tools
     (:require
      [clojure.string :as str]))

(def color-names
  "Sorted map of all 148 lowercase W3C CSS Color 4 named colors to hex
   strings, such as \"red\" to \"#ff0000\"."
  (sorted-map
   "aliceblue" "#f0f8ff"
   "antiquewhite" "#faebd7"
   "aqua" "#00ffff"
   "aquamarine" "#7fffd4"
   "azure" "#f0ffff"
   "beige" "#f5f5dc"
   "bisque" "#ffe4c4"
   "black" "#000000"
   "blanchedalmond" "#ffebcd"
   "blue" "#0000ff"
   "blueviolet" "#8a2be2"
   "brown" "#a52a2a"
   "burlywood" "#deb887"
   "cadetblue" "#5f9ea0"
   "chartreuse" "#7fff00"
   "chocolate" "#d2691e"
   "coral" "#ff7f50"
   "cornflowerblue" "#6495ed"
   "cornsilk" "#fff8dc"
   "crimson" "#dc143c"
   "cyan" "#00ffff"
   "darkblue" "#00008b"
   "darkcyan" "#008b8b"
   "darkgoldenrod" "#b8860b"
   "darkgray" "#a9a9a9"
   "darkgreen" "#006400"
   "darkgrey" "#a9a9a9"
   "darkkhaki" "#bdb76b"
   "darkmagenta" "#8b008b"
   "darkolivegreen" "#556b2f"
   "darkorange" "#ff8c00"
   "darkorchid" "#9932cc"
   "darkred" "#8b0000"
   "darksalmon" "#e9967a"
   "darkseagreen" "#8fbc8f"
   "darkslateblue" "#483d8b"
   "darkslategray" "#2f4f4f"
   "darkslategrey" "#2f4f4f"
   "darkturquoise" "#00ced1"
   "darkviolet" "#9400d3"
   "deeppink" "#ff1493"
   "deepskyblue" "#00bfff"
   "dimgray" "#696969"
   "dimgrey" "#696969"
   "dodgerblue" "#1e90ff"
   "firebrick" "#b22222"
   "floralwhite" "#fffaf0"
   "forestgreen" "#228b22"
   "fuchsia" "#ff00ff"
   "gainsboro" "#dcdcdc"
   "ghostwhite" "#f8f8ff"
   "gold" "#ffd700"
   "goldenrod" "#daa520"
   "gray" "#808080"
   "green" "#008000"
   "greenyellow" "#adff2f"
   "grey" "#808080"
   "honeydew" "#f0fff0"
   "hotpink" "#ff69b4"
   "indianred" "#cd5c5c"
   "indigo" "#4b0082"
   "ivory" "#fffff0"
   "khaki" "#f0e68c"
   "lavender" "#e6e6fa"
   "lavenderblush" "#fff0f5"
   "lawngreen" "#7cfc00"
   "lemonchiffon" "#fffacd"
   "lightblue" "#add8e6"
   "lightcoral" "#f08080"
   "lightcyan" "#e0ffff"
   "lightgoldenrodyellow" "#fafad2"
   "lightgray" "#d3d3d3"
   "lightgreen" "#90ee90"
   "lightgrey" "#d3d3d3"
   "lightpink" "#ffb6c1"
   "lightsalmon" "#ffa07a"
   "lightseagreen" "#20b2aa"
   "lightskyblue" "#87cefa"
   "lightslategray" "#778899"
   "lightslategrey" "#778899"
   "lightsteelblue" "#b0c4de"
   "lightyellow" "#ffffe0"
   "lime" "#00ff00"
   "limegreen" "#32cd32"
   "linen" "#faf0e6"
   "magenta" "#ff00ff"
   "maroon" "#800000"
   "mediumaquamarine" "#66cdaa"
   "mediumblue" "#0000cd"
   "mediumorchid" "#ba55d3"
   "mediumpurple" "#9370db"
   "mediumseagreen" "#3cb371"
   "mediumslateblue" "#7b68ee"
   "mediumspringgreen" "#00fa9a"
   "mediumturquoise" "#48d1cc"
   "mediumvioletred" "#c71585"
   "midnightblue" "#191970"
   "mintcream" "#f5fffa"
   "mistyrose" "#ffe4e1"
   "moccasin" "#ffe4b5"
   "navajowhite" "#ffdead"
   "navy" "#000080"
   "oldlace" "#fdf5e6"
   "olive" "#808000"
   "olivedrab" "#6b8e23"
   "orange" "#ffa500"
   "orangered" "#ff4500"
   "orchid" "#da70d6"
   "palegoldenrod" "#eee8aa"
   "palegreen" "#98fb98"
   "paleturquoise" "#afeeee"
   "palevioletred" "#db7093"
   "papayawhip" "#ffefd5"
   "peachpuff" "#ffdab9"
   "peru" "#cd853f"
   "pink" "#ffc0cb"
   "plum" "#dda0dd"
   "powderblue" "#b0e0e6"
   "purple" "#800080"
   "rebeccapurple" "#663399"
   "red" "#ff0000"
   "rosybrown" "#bc8f8f"
   "royalblue" "#4169e1"
   "saddlebrown" "#8b4513"
   "salmon" "#fa8072"
   "sandybrown" "#f4a460"
   "seagreen" "#2e8b57"
   "seashell" "#fff5ee"
   "sienna" "#a0522d"
   "silver" "#c0c0c0"
   "skyblue" "#87ceeb"
   "slateblue" "#6a5acd"
   "slategray" "#708090"
   "slategrey" "#708090"
   "snow" "#fffafa"
   "springgreen" "#00ff7f"
   "steelblue" "#4682b4"
   "tan" "#d2b48c"
   "teal" "#008080"
   "thistle" "#d8bfd8"
   "tomato" "#ff6347"
   "turquoise" "#40e0d0"
   "violet" "#ee82ee"
   "wheat" "#f5deb3"
   "white" "#ffffff"
   "whitesmoke" "#f5f5f5"
   "yellow" "#ffff00"
   "yellowgreen" "#9acd32"))

;; =============================================================================
;; Utility Functions
;; =============================================================================

(defn clamp
  "Clamp a value between min and max"
  [value min-val max-val]
  (max min-val (min max-val value)))

(defn- finite? [x]
  (and (number? x) (not (NaN? x)) (not (infinite? x))))

#?(:clj
   (defn- ratio->double
     "Use floating-point division to match JavaScript. Clojure's
      (double 2/3) rounds through a decimal and differs by one ulp.
      Use that decimal conversion when either component overflows a double."
     [r]
     (let [n (double (numerator r))
           d (double (denominator r))]
       (if (or (infinite? n) (infinite? d))
         (double r)
         (/ n d)))))

(defn- inexact
  "Turn JVM Ratios into doubles and preserve other numbers."
  [n]
  #?(:clj (cond-> n (ratio? n) ratio->double)
     :cljs n))

(def ^:private max-fractional-double
  "2^52. Doubles at or above this magnitude have no fractional part."
  4503599627370496.0)

(defn- round-places
  "Round a finite number to `places` decimal places and return a double.
   Places may be negative to round to tens, hundreds and so on. Returns x
   unchanged when the scaled value has no fractional part, which also keeps
   Math/round from overflowing a long on the JVM, and when rounding up would
   exceed the largest double. NaN stays NaN: Math/round would turn it into
   0 on the JVM."
  [x places]
  (let [x (double x)]
    (cond
      (NaN? x) x

      (neg? places)
      (let [factor (Math/pow 10 (- places))
            rounded (* (double (Math/round (/ x factor))) factor)]
        (if (infinite? rounded) x rounded))

      :else
      (let [factor (Math/pow 10 places)
            scaled (* x factor)]
        (if (>= (Math/abs scaled) max-fractional-double)
          x
          (/ (double (Math/round scaled)) factor))))))

(defn round
  "Round a number to specified decimal places. Returns a 32-bit integer
   at 0 places when it fits, and a double otherwise. Large values that
   have no fractional digit at the requested precision come back unchanged."
  ([n] (round n 0))
  ([n decimals]
   (let [decimals (or decimals 0)
         rounded (round-places n decimals)]
     (cond-> rounded
       (and (= decimals 0) (<= -2147483648 rounded 2147483647)) int))))

(defn round-int
  "Round a number to the nearest integer. Same as `(round n 0)`: returns a
   32-bit integer when it fits and a double otherwise. Ties round toward
   positive infinity."
  [n]
  (round n 0))

(defn- round-significant
  "Round a finite number to `digits` significant digits."
  [x digits]
  (if (zero? x)
    0.0
    (let [magnitude (long (Math/floor (Math/log10 (Math/abs (double x)))))]
      (round-places x (- digits 1 magnitude)))))

(defn- rounding-fn
  [{:keys [decimal-places significant-digits] :as options}]
  (cond
    (and decimal-places significant-digits)
    (throw (ex-info (str "Pass either :decimal-places or :significant-digits,"
                         " not both")
                    {:options options}))

    (some? decimal-places)
    (if (and (integer? decimal-places) (<= 0 decimal-places 15))
      #(round-places % decimal-places)
      (throw (ex-info ":decimal-places must be an integer from 0 to 15"
                      {:options options})))

    (some? significant-digits)
    (if (and (integer? significant-digits) (<= 1 significant-digits 17))
      #(round-significant % significant-digits)
      (throw (ex-info ":significant-digits must be an integer from 1 to 17"
                      {:options options})))

    :else
    (throw (ex-info "Pass :decimal-places or :significant-digits"
                    {:options options}))))

(defn round-coords
  "Round each coordinate in `coords` for display and return a vector.
   Conversions such as rgb->oklab return full precision; round only the
   values you show or export.

   options takes exactly one of:
   - :decimal-places, an integer from 0 to 15
   - :significant-digits, an integer from 1 to 17

   Returns doubles, even at 0 decimal places; use round-int for integers.
   Ties round up, toward positive infinity, as Math/round does. Rounding
   works on the binary double, so 1.005 rounds to 1.0 at 2 places: the
   stored value is slightly below 1.005. Results match on the JVM and in
   JavaScript.

   NaN and infinite values pass through unchanged. Throws ex-info for invalid
   options or non-numeric coordinates."
  [coords options]
  (when-not (sequential? coords)
    (throw (ex-info "Coordinates must be a vector or list" {:coords coords})))
  (let [round-one (rounding-fn options)]
    (mapv (fn [x]
            (cond
              (finite? x) (round-one x)
              (number? x) x
              :else (throw (ex-info "Coordinates must be numbers"
                                    {:coords coords}))))
          coords)))

(defn parse-int
  "Parse the string `s` as an integer in `radix` (10 by default). Throws on
   invalid input on the JVM and returns NaN in ClojureScript."
  ([s] (parse-int s 10))
  ([s radix]
   #?(:clj (Integer/parseInt s (or radix 10))
      :cljs (js/parseInt s (or radix 10)))))

;; =============================================================================
;; Color Format Validation
;; =============================================================================

(defn valid-hex?
  "Check if string is a valid 3- or 6-digit hex color (with or without a
   leading #), or a 4- or 8-digit hex color with alpha (leading # required).
   Returns true or false."
  [hex]
  (boolean
   (and (string? hex)
        (re-matches
         #"^(?:#?(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6})|#(?:[0-9a-fA-F]{4}|[0-9a-fA-F]{8}))$"
         hex))))

(defn valid-rgb?
  "Check if vector is a valid RGB color"
  [rgb]
  (and (vector? rgb)
       (= 3 (count rgb))
       (every? #(and (number? %) (<= 0 % 255)) rgb)))

(defn valid-rgba?
  "Check if vector is a valid RGBA color"
  [rgba]
  (and (vector? rgba)
       (= 4 (count rgba))
       (every? #(and (number? %) (<= 0 % 255)) (take 3 rgba))
       (let [alpha (nth rgba 3)]
         (and (number? alpha) (<= 0 alpha 1)))))

(defn valid-hsl?
  "Check if vector is a valid HSL color"
  [hsl]
  (and (vector? hsl)
       (= 3 (count hsl))
       (let [[h s l] hsl]
         (and (number? h) (<= 0 h 360)
              (number? s) (<= 0 s 100)
              (number? l) (<= 0 l 100)))))

(defn valid-hsv?
  "Check if vector is a valid HSV color"
  [hsv]
  (and (vector? hsv)
       (= 3 (count hsv))
       (let [[h s v] hsv]
         (and (number? h) (<= 0 h 360)
              (number? s) (<= 0 s 100)
              (number? v) (<= 0 v 100)))))

(def ^:private css-number-pattern
  "(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?")

(defn- css-channels-pattern [channels]
  (str/join "(?:\\s*,\\s*|\\s+)"
            (repeat channels (str "(" css-number-pattern ")"))))

(defn- css-color-pattern [function-name channels]
  (re-pattern
   (str "^\\s*" function-name "\\s*\\(\\s*"
        (css-channels-pattern channels)
        "\\s*\\)\\s*$")))

(def ^:private css-rgb-pattern (css-color-pattern "[rR][gG][bB]" 3))
(def ^:private css-rgba-pattern (css-color-pattern "[rR][gG][bB][aA]" 4))
(def ^:private css-rgb-or-rgba-pattern
  (re-pattern
   (str "^\\s*[rR][gG][bB](?:\\s*\\(\\s*"
        (css-channels-pattern 3)
        "|[aA]\\s*\\(\\s*"
        (css-channels-pattern 4)
        ")\\s*\\)\\s*$")))

(defn valid-css-rgb?
  "Check if string is a CSS rgb() color in a supported format. Checks the
   format only: \"rgb(300,0,0)\" is valid, and parse-css-color-components
   returns nil for it."
  [css-str]
  (and (string? css-str)
       (boolean (re-matches css-rgb-pattern css-str))))

(defn valid-css-rgba?
  "Check if string is a CSS rgba() color in a supported format, with an
   alpha from 0 to 1. Does not check the channels: \"rgba(300,0,0,0.5)\" is
   valid, and parse-css-color-components returns nil for it."
  [css-str]
  (and (string? css-str)
       (boolean
        (when-let [matches (re-matches css-rgba-pattern css-str)]
          (when-let [alpha (parse-double (nth matches 4))]
            (<= 0 alpha 1))))))

;; =============================================================================
;; Color Format Conversions
;; =============================================================================

(defn normalize-hex
  "Normalize a 3-, 4-, 6- or 8-digit hex color to #rrggbb or #rrggbbaa."
  [hex]
  (let [clean-hex (str/replace hex #"^#" "")
        len (count clean-hex)]
    (str "#" (if (or (= 3 len) (= 4 len))
               (apply str (mapcat #(repeat 2 %) clean-hex))
               clean-hex))))

(defn hex->rgb
  "Convert hex color to RGB vector"
  [hex]
  {:pre [(valid-hex? hex)]}
  (let [normalized (normalize-hex hex)
        hex-val (subs normalized 1)]
    [(parse-int (subs hex-val 0 2) 16)
     (parse-int (subs hex-val 2 4) 16)
     (parse-int (subs hex-val 4 6) 16)]))

(defn rgb->hex
  "Convert RGB vector to hex string"
  [rgb]
  {:pre [(valid-rgb? rgb)]}
  (let [[r g b] rgb
        to-hex #(let [n (-> % (clamp 0 255) double Math/round int)
                      hex-str #?(:clj (Integer/toString n 16)
                                 :cljs (.toString n 16))]
                  (if (= 1 (count hex-str))
                    (str "0" hex-str)
                    hex-str))]
    (str "#" (to-hex r) (to-hex g) (to-hex b))))

(defn clamp-rgb
  "Clamp each channel of an RGB vector [r g b] to the 0 to 255 range and
   keep fractions. Use it on computed channels, such as oklab->rgb output,
   before passing them to ->hex or color, which reject values outside that
   range.

   Clamping an out-of-gamut color changes its hue and lightness. It does
   not find the closest in-gamut color."
  [rgb]
  {:pre [(vector? rgb) (= 3 (count rgb)) (every? finite? rgb)]}
  (mapv #(clamp % 0.0 255.0) rgb))

(defn hex->rgba
  "Convert a 3-, 4-, 6- or 8-digit hex color to an RGBA vector with optional
   alpha override. 4- and 8-digit hex strings extract their alpha channel as a
   double from 0.0 to 1.0. JVM Ratio opacities are converted to doubles."
  ([hex] (hex->rgba hex nil))
  ([hex alpha]
   {:pre [(valid-hex? hex)]}
   (let [normalized (normalize-hex hex)
         hex-val (subs normalized 1)
         rgb [(parse-int (subs hex-val 0 2) 16)
              (parse-int (subs hex-val 2 4) 16)
              (parse-int (subs hex-val 4 6) 16)]
         resolved-alpha (cond
                          (some? alpha) (inexact alpha)
                          (= 8 (count hex-val)) (/ (parse-int (subs hex-val 6 8) 16) 255.0)
                          :else 1)]
     (conj rgb resolved-alpha))))

(defn rgba->hex
  "Convert RGBA vector to hex string (ignoring alpha)"
  [rgba]
  {:pre [(valid-rgba? rgba)]}
  (rgb->hex (into [] (take 3 rgba))))

(defn- round-coord
  "Round a computed coordinate to a whole number. A value within 1e-9 of a
   tie counts as the tie: the exact answer is x.5 and floating point lands
   a hair on either side, so without this the JVM and ClojureScript round
   the same color differently."
  [x]
  (round-int (round-places x 9)))

;; The HSL and HSV conversions divide by doubles. Dividing integers is exact
;; on the JVM, where (/ 153 255) is the ratio 3/5, and floating point in
;; ClojureScript, so the platforms differ in the last bit of every result.
(defn- rgb->hsl-coords [rgb]
  {:pre [(valid-rgb? rgb)]}
  (let [[r g b] (map #(/ % 255.0) rgb)
        max-val (max r g b)
        min-val (min r g b)
        diff (- max-val min-val)
        l (/ (+ max-val min-val) 2)
        s (if (zero? diff)
            0
            (if (< l 0.5)
              (/ diff (+ max-val min-val))
              (/ diff (- 2 max-val min-val))))
        h (cond
            (zero? diff) 0
            (= max-val r) (mod (/ (- g b) diff) 6)
            (= max-val g) (+ (/ (- b r) diff) 2)
            (= max-val b) (+ (/ (- r g) diff) 4))]
    (mapv double [(* h 60) (* s 100) (* l 100)])))

(defn rgb->hsl
  "Convert RGB to HSL, rounded to whole coordinates by default.
   Pass {:full-precision? true} to preserve the computed doubles."
  ([rgb] (rgb->hsl rgb {}))
  ([rgb options]
   (cond->> (rgb->hsl-coords rgb)
     (not (:full-precision? options)) (mapv round-coord))))

(defn- hsl->rgb-coords [hsl]
  {:pre [(valid-hsl? hsl)]}
  (let [[h s l] hsl
        h-norm (/ h 360.0)
        s-norm (/ s 100.0)
        l-norm (/ l 100.0)
        abs-fn #(if (< % 0) (- %) %)
        c (* (- 1 (abs-fn (- (* 2 l-norm) 1))) s-norm)
        x (* c (- 1 (abs-fn (- (mod (* h-norm 6) 2) 1))))
        m (- l-norm (/ c 2))
        [r' g' b'] (cond
                     (< h-norm (/ 1.0 6)) [c x 0]
                     (< h-norm (/ 2.0 6)) [x c 0]
                     (< h-norm (/ 3.0 6)) [0 c x]
                     (< h-norm (/ 4.0 6)) [0 x c]
                     (< h-norm (/ 5.0 6)) [x 0 c]
                     :else [c 0 x])]
    (clamp-rgb
     (mapv double [(* (+ r' m) 255) (* (+ g' m) 255) (* (+ b' m) 255)]))))

(defn hsl->rgb
  "Convert HSL to RGB, rounded to 8-bit channels by default.
   Pass {:full-precision? true} to preserve fractional channels."
  ([hsl] (hsl->rgb hsl {}))
  ([hsl options]
   (cond->> (hsl->rgb-coords hsl)
     (not (:full-precision? options)) (mapv round-coord))))

(defn hex->hsl
  "Convert hex to HSL"
  [hex]
  {:pre [(valid-hex? hex)]}
  (-> hex hex->rgb rgb->hsl))

(defn hsl->hex
  "Convert HSL to hex"
  [hsl]
  {:pre [(valid-hsl? hsl)]}
  (-> hsl hsl->rgb rgb->hex))

(defn- rgb->hsv-coords [rgb]
  {:pre [(valid-rgb? rgb)]}
  (let [[r g b] (map #(/ % 255.0) rgb)
        max-val (max r g b)
        min-val (min r g b)
        diff (- max-val min-val)
        v max-val
        s (if (zero? max-val) 0 (/ diff max-val))
        h (cond
            (zero? diff) 0
            (= max-val r) (mod (/ (- g b) diff) 6)
            (= max-val g) (+ (/ (- b r) diff) 2)
            (= max-val b) (+ (/ (- r g) diff) 4))]
    (mapv double [(* h 60) (* s 100) (* v 100)])))

(defn rgb->hsv
  "Convert RGB to HSV, rounded to whole coordinates by default.
   Pass {:full-precision? true} to preserve the computed doubles."
  ([rgb] (rgb->hsv rgb {}))
  ([rgb options]
   (cond->> (rgb->hsv-coords rgb)
     (not (:full-precision? options)) (mapv round-coord))))

(defn- hsv->rgb-coords [hsv]
  {:pre [(valid-hsv? hsv)]}
  (let [[h s v] hsv
        h-norm (/ h 360.0)
        s-norm (/ s 100.0)
        v-norm (/ v 100.0)
        c (* v-norm s-norm)
        abs-fn #(if (< % 0) (- %) %)
        x (* c (- 1 (abs-fn (- (mod (* h-norm 6) 2) 1))))
        m (- v-norm c)
        [r' g' b'] (cond
                     (< h-norm (/ 1.0 6)) [c x 0]
                     (< h-norm (/ 2.0 6)) [x c 0]
                     (< h-norm (/ 3.0 6)) [0 c x]
                     (< h-norm (/ 4.0 6)) [0 x c]
                     (< h-norm (/ 5.0 6)) [x 0 c]
                     :else [c 0 x])]
    (clamp-rgb
     (mapv double [(* (+ r' m) 255) (* (+ g' m) 255) (* (+ b' m) 255)]))))

(defn hsv->rgb
  "Convert HSV to RGB, rounded to 8-bit channels by default.
   Pass {:full-precision? true} to preserve fractional channels."
  ([hsv] (hsv->rgb hsv {}))
  ([hsv options]
   (cond->> (hsv->rgb-coords hsv)
     (not (:full-precision? options)) (mapv round-coord))))

(defn normalize-css-color-string
  "Normalize CSS color string by removing extra spaces and standardizing separators"
  [css-str]
  (-> css-str
      str/trim
      str/lower-case
      (str/replace #"\s+" " ")     ; collapse whitespace runs first
      (str/replace #" ?, ?" ",")   ; normalize comma separators
      (str/replace #"\( ?" "(")    ; remove space after opening paren
      (str/replace #" ?\)" ")")))  ; remove space before closing paren

(defn- parse-css-channel [s]
  (if (or (str/index-of s ".")
          (str/index-of s "e")
          (str/index-of s "E"))
    (parse-double s)
    (or (parse-long s) (parse-double s))))

(defn parse-css-color-components
  "Parse CSS rgb() or rgba() string into color component vector.

  Extracts the color components in a single case-insensitive regex pass.
  Handles various formatting variations including different spacing and case.

  Args:
    css-str - A CSS color string in format:
              - 'rgb(r,g,b)' or 'rgb(r g b)'
              - 'rgba(r,g,b,a)' or 'rgba(r g b a)'
              - Case insensitive, flexible whitespace

  Returns:
    - For rgb(): [r g b] where r, g, b are numbers 0-255
    - For rgba(): [r g b a] with RGB numbers 0-255 and alpha 0.0-1.0
    - nil if the string doesn't match expected format or values are out of range

  Examples:
    (parse-css-color-components \"rgb(255,0,0)\") => [255 0 0]
    (parse-css-color-components \"RGB( 255 , 0 , 0 )\") => [255 0 0]
    (parse-css-color-components \"rgba(255,0,0,0.5)\") => [255 0 0 0.5]
    (parse-css-color-components \"rgb(256,0,0)\") => nil (out of range)"
  [css-str]
  (when (string? css-str)
    (when-let [[_ r1 g1 b1 r2 g2 b2 a2] (re-matches css-rgb-or-rgba-pattern css-str)]
      (if r1
        (let [r (parse-css-channel r1)
              g (parse-css-channel g1)
              b (parse-css-channel b1)]
          (when (and r g b (<= 0 r 255) (<= 0 g 255) (<= 0 b 255))
            [r g b]))
        (let [r (parse-css-channel r2)
              g (parse-css-channel g2)
              b (parse-css-channel b2)
              a (parse-double a2)]
          (when (and r g b a (<= 0 r 255) (<= 0 g 255) (<= 0 b 255) (<= 0 a 1))
            [r g b a]))))))

(defn parse-css-rgb
  "Parse CSS rgb() string to RGB vector. Throws ex-info for a channel above
   255, which valid-css-rgb? accepts."
  [css-str]
  {:pre [(valid-css-rgb? css-str)]}
  (if-let [rgb (parse-css-color-components css-str)]
    rgb
    (throw (ex-info "Invalid CSS RGB format" {:input css-str}))))

(defn parse-css-rgba
  "Parse CSS rgba() string to RGBA vector. Throws ex-info for a channel above
   255, which valid-css-rgba? accepts."
  [css-str]
  {:pre [(valid-css-rgba? css-str)]}
  (if-let [rgba (parse-css-color-components css-str)]
    rgba
    (throw (ex-info "Invalid CSS RGBA format" {:input css-str}))))

;; =============================================================================
;; Colorspace protocol
;; =============================================================================

(defprotocol Colorspace
  "Convert a value into another colorspace. Implementations follow the
   -><colorspace>-space naming convention."
  (->rgb-space [c]
    "Convert c to a Color record, keeping fractional channels.

     Oklab can describe colors outside the sRGB gamut, and Color cannot
     hold channels below 0 or above 255. Oklab input is clamped per
     channel with clamp-rgb, which shifts the hue and lightness of
     out-of-gamut colors. Throws when the coordinates are so large that
     the conversion overflows.

     Channels keep full precision, except that a channel within 1e-9 of a
     whole number snaps to it, so an 8-bit color survives a round trip
     through another colorspace. Round the result with round-coords, or
     pass :decimal-places to ->css, for display.")
  (->oklab-space [c]
    "Convert c to an Oklab record."))

;; =============================================================================
;; Color Record Type
;; =============================================================================

#?(:cljs
   (defn- plain-decimal
     "Write the string JavaScript gives a number below 1e-6, such as
      \"2.8e-14\", as the plain decimal the JVM prints. Any other string
      passes through: color channels never reach the 1e21 where JavaScript
      uses a positive exponent."
     [s]
     (if-let [[_ sign digit fraction exponent]
              (re-matches #"(-?)(\d)(?:\.(\d+))?e-(\d+)" s)]
       (str sign "0."
            (str/join (repeat (dec (js/parseInt exponent 10)) "0"))
            digit fraction)
       s)))

(defn- css-number [n]
  #?(:clj (.toPlainString (.stripTrailingZeros (bigdec (double n))))
     :cljs (plain-decimal (str n))))

(def ^:private min-alpha-decimal-places
  "Decimal places alpha keeps under :decimal-places. Alpha runs from 0 to
   1, so rounding it like a 0 to 255 channel would change the opacity.
   Browsers serialize alpha with up to 3 decimals too."
  3)

(defn- round-css-coords
  "Round RGBA coordinates for CSS output. :decimal-places applies to the
   RGB channels; alpha keeps at least min-alpha-decimal-places. Channels
   stay within 0 to 255: 255 is 300 at one significant digit."
  [rgba {:keys [decimal-places] :as options}]
  (let [[r g b a] (round-coords rgba options)
        alpha (if (some-> decimal-places (< min-alpha-decimal-places))
                (round-places (nth rgba 3) min-alpha-decimal-places)
                a)]
    (conj (mapv #(clamp % 0.0 255.0) [r g b]) alpha)))

(defn- css-rgba [rgba options]
  (let [coords (if (seq options) (round-css-coords rgba options) rgba)
        parts (map css-number coords)]
    (str "rgba(" (str/join "," parts) ")")))

(defrecord Color [r g b a]
  Object
  (toString [_]
    (if (= a 1.0)
      (rgb->hex [r g b])
      (css-rgba [r g b a] {}))))

(defrecord Oklab [L a b alpha])

(defn color?
  "Check if value is a Color record"
  [x]
  (instance? Color x))

(defn ->color
  "Create a Color record, truncating RGB channels by default.
   The five-argument form accepts {:full-precision? true} to keep fractions."
  ([r g b] (->color r g b 1.0))
  ([r g b a] (->color r g b a {}))
  ([r g b a options]
   {:pre [(and (>= r 0) (<= r 255))
          (and (>= g 0) (<= g 255))
          (and (>= b 0) (<= b 255))
          (and (>= a 0) (<= a 1))]}
   (let [[r g b] (cond->> [r g b]
                   (not (:full-precision? options)) (mapv int))]
     (->Color r g b (double a)))))

(defn color-from-hex
  "Create a Color record from a 3-, 4-, 6- or 8-digit hex string."
  [hex-str]
  {:pre [(valid-hex? hex-str)]}
  (let [[r g b a] (hex->rgba hex-str)]
    (->color r g b a)))

(defn color-from-rgb
  "Create a Color record from RGB vector"
  [rgb-vec]
  {:pre [(valid-rgb? rgb-vec)]}
  (let [[r g b] rgb-vec]
    (->color r g b)))

(defn color-from-rgba
  "Create a Color record from RGBA vector"
  [rgba-vec]
  {:pre [(valid-rgba? rgba-vec)]}
  (let [[r g b a] rgba-vec]
    (->color r g b a)))

(defn color-from-hsl
  "Create a Color record from HSL vector"
  [hsl-vec]
  {:pre [(valid-hsl? hsl-vec)]}
  (let [rgb (hsl->rgb hsl-vec)]
    (color-from-rgb rgb)))

(defn color-from-hsv
  "Create a Color record from HSV vector"
  [hsv-vec]
  {:pre [(valid-hsv? hsv-vec)]}
  (let [rgb (hsv->rgb hsv-vec)]
    (color-from-rgb rgb)))

(declare name->hex oklab->rgb oklch->oklab snap-channel)

(def ^:private css-signed-number-pattern
  "[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?")

(def ^:private css-fn-components-re
  (let [component (str "(" css-signed-number-pattern "(?:%|deg|°)?)")
        separator "(?:\\s*,\\s*|\\s+)"
        alpha-separator "(?:\\s*[,/]\\s*|\\s+)"]
    (re-pattern (str "^" component separator component separator component
                     "(?:" alpha-separator component ")?$"))))

(def ^:private css-fn-component-re
  (re-pattern (str "(" css-signed-number-pattern ")(%|deg|°)?")))

(def ^:private css-plain-units #{nil "%"})
(def ^:private css-angle-units #{nil "deg" "°"})

(defn- parse-css-fn-components [body]
  (when-let [[_ & parts] (re-matches css-fn-components-re (str/trim body))]
    (let [parsed (for [part parts :when part]
                   (let [[_ n unit] (re-matches css-fn-component-re part)]
                     {:n (parse-double n) :unit unit}))]
      (when (every? #(finite? (:n %)) parsed)
        (vec parsed)))))

(defn- css-fn-units-valid? [comps allowed-units]
  (every? (fn [[{:keys [unit]} allowed]] (contains? allowed unit))
          (map vector comps (conj allowed-units css-plain-units))))

(defn- css-scaled [{:keys [n unit]} full]
  (if (= "%" unit)
    (/ (* n full) 100.0)
    n))

(defn- parse-css-functional-rgba
  "Parse CSS hsl(), hsla(), oklab(), or oklch() string into a full-precision
   [r g b a] vector, or nil if the string is not a valid functional color."
  [css-str]
  (when-let [[_ fn-name body] (re-matches #"^\s*([a-zA-Z]+)\s*\((.*)\)\s*$" css-str)]
    (let [fn-lower (str/lower-case fn-name)]
      (when (#{"hsl" "hsla" "oklab" "oklch"} fn-lower)
        (when-let [comps (parse-css-fn-components body)]
          (let [alpha-comp (nth comps 3 nil)
                alpha (if alpha-comp (css-scaled alpha-comp 1.0) 1.0)]
            (when (<= 0 alpha 1)
              (case fn-lower
                ("hsl" "hsla")
                (when (css-fn-units-valid? comps [css-angle-units css-plain-units css-plain-units])
                  (let [[h s l] comps
                        hsl [(mod (:n h) 360) (:n s) (:n l)]]
                    (when (valid-hsl? hsl)
                      (conj (hsl->rgb-coords hsl) (double alpha)))))

                "oklab"
                (when (css-fn-units-valid? comps [css-plain-units css-plain-units css-plain-units])
                  (let [[l a b] comps
                        rgb (oklab->rgb [(css-scaled l 1.0)
                                         (css-scaled a 0.4)
                                         (css-scaled b 0.4)])]
                    (when (every? finite? rgb)
                      (conj (mapv snap-channel (clamp-rgb rgb)) (double alpha)))))

                "oklch"
                (when (css-fn-units-valid? comps [css-plain-units css-plain-units css-angle-units])
                  (let [[l c h] comps
                        chroma (css-scaled c 0.4)]
                    (when-not (neg? chroma)
                      (let [rgb (oklab->rgb (oklch->oklab [(css-scaled l 1.0) chroma (:n h)]))]
                        (when (every? finite? rgb)
                          (conj (mapv snap-channel (clamp-rgb rgb)) (double alpha)))))))))))))))

;; Helper function to normalize color inputs
(defn- normalize-color-input
  "Convert various color inputs to Color record"
  [color-input]
  (cond
    (color? color-input) color-input
    (string? color-input)
    (cond
      (valid-hex? color-input)
      (color-from-hex color-input)

      (name->hex (str/trim color-input))
      (color-from-hex (name->hex (str/trim color-input)))

      :else
      (if-let [coords (parse-css-color-components color-input)]
        (if (= 4 (count coords))
          (->color (nth coords 0) (nth coords 1) (nth coords 2) (nth coords 3))
          (->color (nth coords 0) (nth coords 1) (nth coords 2)))
        (if-let [[r g b a] (parse-css-functional-rgba color-input)]
          (->color (round-coord r) (round-coord g) (round-coord b) a)
          (cond
            (valid-css-rgb? color-input)
            (throw (ex-info "Invalid CSS RGB format" {:input color-input}))
            (valid-css-rgba? color-input)
            (throw (ex-info "Invalid CSS RGBA format" {:input color-input}))
            :else
            (throw (ex-info "Invalid color string format" {:input color-input}))))))
    (vector? color-input) (if (= 4 (count color-input))
                            (color-from-rgba color-input)
                            (color-from-rgb color-input))
    (satisfies? Colorspace color-input) (->rgb-space color-input)
    :else (throw (ex-info "Invalid color input" {:input color-input
                                                 :reason :unknown-format}))))

(defn- rgba-coords
  "Read RGB or RGBA channels, supplying opaque alpha for RGB input."
  [input]
  (cond
    (string? input)
    (if-let [coords (parse-css-color-components input)]
      (if (= 3 (count coords))
        (conj coords 1.0)
        coords)
      (if-let [coords (parse-css-functional-rgba input)]
        coords
        (let [{:keys [r g b a]} (normalize-color-input input)]
          [r g b a])))

    (valid-rgb? input) (conj input 1.0)
    (valid-rgba? input) input
    :else (let [{:keys [r g b a]} (normalize-color-input input)]
            [r g b a])))

;; Convenient factory function
(defn color
  "Create a Color record from various input formats.
   
   Usage:
   (color 255 0 0)           ; RGB values
   (color 255 0 0 0.8)       ; RGBA values  
   (color \"#ff0000\")         ; Hex string
   (color [255 0 0])         ; RGB vector
   (color [255 0 0 0.8])     ; RGBA vector
   (color (color 255 0 0))   ; From another Color record
   (color [10.7 20.2 30.9] {:full-precision? true}) ; Keep RGB fractions"
  ([input] (normalize-color-input input))
  ([input options]
   (let [[r g b a] (rgba-coords input)]
     (->color r g b a options)))
  ([r g b] (->color r g b))
  ([r g b a] (->color r g b a)))

(defn ->rgb
  "Convert a color to an RGB vector, preserving fractional channels."
  [color]
  (subvec (rgba-coords color) 0 3))

(defn ->rgba
  "Convert a color to an RGBA vector, preserving fractional channels."
  [color]
  (rgba-coords color))

(defn ->hex
  "Convert Color to hex string"
  [color]
  (rgb->hex (->rgb color)))

(defn ->css
  "Export a color as CSS rgba(), preserving fractional channels by default.
   Pass :decimal-places (0-15) or :significant-digits (1-17) to round only
   this output. Passing both throws, as with round-coords. :decimal-places
   rounds the RGB channels; alpha keeps at least 3 places, so whole-number
   channels do not change the opacity."
  ([color] (->css color {}))
  ([color options]
   (css-rgba (->rgba color) options)))

(defn ->hsl
  "Convert Color to HSL vector"
  [color]
  (rgb->hsl (->rgb color)))

(defn ->hsv
  "Convert Color to HSV vector"
  [color]
  (rgb->hsv (->rgb color)))

(defn- hsl-coords
  "Unrounded HSL of any color input. ->hsl rounds for display, so reading a
   hue, saturation or lightness through it is off by up to half a unit."
  [color]
  (rgb->hsl-coords (->rgb color)))

;; =============================================================================
;; Color Manipulation
;; =============================================================================

(defn- adjust-hsl
  "Apply `f` to the HSL coordinates of `color` and return 8-bit RGB
   channels. Works at full precision and rounds once at the end: rounding
   HSL to whole numbers on the way would move the color even when `f`
   changes nothing."
  [color f]
  (->> (hsl-coords color) f hsl->rgb-coords (mapv round-coord)))

(defn- like-input
  "Return 8-bit `rgb` as a Color, hex string or vector, following `color`.
   Any record, such as an Oklab, gets a Color."
  [color rgb]
  (cond
    (record? color) (color-from-rgb rgb)
    (string? color) (rgb->hex rgb)
    (vector? color) rgb))

(defn lighten
  "Lighten a color by a percentage (0-1)"
  [color amount]
  (like-input color
              (adjust-hsl color (fn [[h s l]]
                                  [h s (clamp (+ l (* amount 100)) 0 100)]))))

(defn darken
  "Darken a color by a percentage (0-1)"
  [color amount]
  (lighten color (- amount)))

(defn saturate
  "Increase saturation of a color by a percentage (0-1)"
  [color amount]
  (let [rgb (adjust-hsl color (fn [[h s l]]
                                [h (clamp (+ s (* amount 100)) 0 100) l]))]
    (if (string? color)
      (rgb->hex rgb)
      rgb)))

(defn desaturate
  "Decrease saturation of a color by a percentage (0-1)"
  [color amount]
  (saturate color (- amount)))

(defn adjust-hue
  "Adjust the hue of a color by degrees"
  [color degrees]
  (like-input color
              (adjust-hsl color (fn [[h s l]]
                                  [(mod (+ h degrees) 360) s l]))))

(defn invert
  "Invert a color"
  [color]
  (let [color-record (normalize-color-input color)
        [r g b] (->rgb color-record)
        inverted [(- 255 r) (- 255 g) (- 255 b)]]
    (cond
      (record? color) (color-from-rgb inverted)
      (string? color) (rgb->hex inverted)
      (vector? color) inverted)))

(defn grayscale
  "Convert a color to grayscale"
  [color]
  (let [color-record (normalize-color-input color)
        [r g b] (->rgb color-record)
        gray (round-int (+ (* 0.299 r) (* 0.587 g) (* 0.114 b)))
        gray-rgb [gray gray gray]]
    (if (string? color)
      (rgb->hex gray-rgb)
      gray-rgb)))

;; =============================================================================
;; Color Mixing and Blending
;; =============================================================================

(defn mix
  "Mix two colors with optional ratio (0-1, default 0.5).
   Vector results keep fractional channels; hex and Color results quantize
   once to the nearest 8-bit channel."
  ([color1 color2] (mix color1 color2 0.5))
  ([color1 color2 ratio]
   (let [ratio (inexact (or ratio 0.5))
         rgb1 (->rgb color1)
         rgb2 (->rgb color2)
         mixed (cond
                 (zero? ratio) (mapv inexact rgb1)
                 (== ratio 1) (mapv inexact rgb2)
                 :else (mapv #(+ %1 (* (- %2 %1) ratio)) rgb1 rgb2))]
     (cond
       (record? color1) (color-from-rgb (mapv round-int mixed))
       (string? color1) (rgb->hex mixed)
       (vector? color1) mixed))))

;; =============================================================================
;; Contrast and Accessibility
;; =============================================================================

(defn- to-linear-rgb
  "Remove sRGB gamma encoding from a channel in the 0-1 range."
  [c]
  (if (<= c 0.04045)
    (/ c 12.92)
    (Math/pow (/ (+ c 0.055) 1.055) 2.4)))

(defn luminance
  "Calculate relative luminance of a color"
  [color]
  (let [[r g b] (->rgb color)]
    (+ (* 0.2126 (to-linear-rgb (/ r 255.0)))
       (* 0.7152 (to-linear-rgb (/ g 255.0)))
       (* 0.0722 (to-linear-rgb (/ b 255.0))))))

(defn- contrast-ratio-from-luminances
  "WCAG contrast ratio from two precomputed relative luminances."
  [lum1 lum2]
  (/ (+ (max lum1 lum2) 0.05)
     (+ (min lum1 lum2) 0.05)))

(defn- raw-contrast-ratio
  "WCAG contrast ratio between two colors, without rounding. Threshold checks
   use this value: a ratio of 4.4999 does not meet 4.5."
  [color1 color2]
  (contrast-ratio-from-luminances (luminance color1) (luminance color2)))

(defn contrast-ratio
  "Calculate the WCAG contrast ratio between two colors, from 1 to 21.
   Rounds to 2 decimal places for display. accessible? and the other
   threshold checks compare the unrounded ratio."
  [color1 color2]
  (round (raw-contrast-ratio color1 color2) 2))

(defn- contrast-threshold
  "Minimum WCAG contrast ratio for a level. nil means AA for normal text,
   the default. Throws for any other unknown level: quietly checking a
   mistyped :aaa as :aa would report colors as accessible that are not."
  [level]
  (case level
    :aaa 7
    :aa-large 3
    (:aa nil) 4.5
    (throw (ex-info "Unknown WCAG level. Use :aa, :aa-large or :aaa"
                    {:level level
                     :expected #{:aa :aa-large :aaa}}))))

(defn accessible?
  "Check if two colors meet a WCAG contrast level.
   level is :aa (4.5, the default), :aa-large (3) or :aaa (7); any other
   level throws. Compares the unrounded contrast ratio, so a pair at 4.4999
   fails :aa even though contrast-ratio displays 4.5."
  ([color1 color2] (accessible? color1 color2 :aa))
  ([color1 color2 level]
   (>= (raw-contrast-ratio color1 color2)
       (contrast-threshold level))))

(defn most-readable
  "Return the original candidate with the highest unrounded WCAG contrast
   on background. Ties keep the earlier candidate. Supply :level to require
   :aa, :aa-large or :aaa. With :prefer :first, return the first candidate
   meeting the level (default :aa). Return nil when no candidate qualifies.
   Composite translucent colors onto their surface before calling."
  ([background candidates] (most-readable background candidates {}))
  ([background candidates {:keys [level prefer method]
                           :or {prefer :best method :wcag}}]
   (when-not (= method :wcag)
     (throw (ex-info "Unknown contrast method" {:method method})))
   (let [threshold (when (or level (= prefer :first))
                     (contrast-threshold level))]
     (when-not (or (= prefer :first) (= prefer :best))
       (throw (ex-info "Unknown candidate preference" {:prefer prefer})))
     (when (seq candidates)
       (let [bg-lum (luminance background)]
         (case prefer
           :first (first (filter #(>= (contrast-ratio-from-luminances
                                       bg-lum (luminance %))
                                      threshold)
                                 candidates))
           :best (first
                  (reduce (fn [[_ best-ratio :as best] candidate]
                            (let [ratio (contrast-ratio-from-luminances
                                         bg-lum (luminance candidate))]
                              (if (and (> ratio best-ratio)
                                       (or (nil? threshold) (>= ratio threshold)))
                                [candidate ratio]
                                best)))
                          [nil 0] candidates))))))))

(defn find-accessible-color
  "Find the variant of `target-color` nearest to it in lightness that meets
   a WCAG contrast level against `background`.

   Keeps the hue and saturation of the target and tries each whole HSL
   lightness from 0 to 100, nearest the target's own lightness first. When
   a darker and a lighter variant are equally near, the darker one is tried
   first.

   Returns the target itself when it already meets the level, and nil when
   no lightness does. No color reaches :aaa on a mid-tone background.

   level is :aa (4.5, the default), :aa-large (3) or :aaa (7). Returns a
   hex string for string input and an RGB vector otherwise."
  ([background target-color]
   (find-accessible-color background target-color :aa))
  ([background target-color level]
   (let [threshold (contrast-threshold level)
         bg-lum (luminance background)
         target-rgb (->rgb target-color)
         target-lum (luminance target-rgb)
         string-input? (string? target-color)]
     (if (>= (contrast-ratio-from-luminances bg-lum target-lum) threshold)
       ;; Keep a passing target unchanged instead of searching the grid.
       (if string-input?
         (rgb->hex target-rgb)
         target-rgb)
       (let [[h s l] (rgb->hsl-coords target-rgb)
             target-l (double l)
             start-lo (long (Math/floor target-l))]
         (loop [lo start-lo
                hi (inc start-lo)]
           (when (or (>= lo 0) (<= hi 100))
             (let [pick-lo? (and (>= lo 0)
                                 (or (> hi 100)
                                     (<= (- target-l (double lo))
                                         (- (double hi) target-l))))
                   cand-l (if pick-lo? lo hi)
                   cand-rgb (hsl->rgb [h s cand-l])]
               (if (>= (contrast-ratio-from-luminances bg-lum (luminance cand-rgb))
                       threshold)
                 (if string-input?
                   (rgb->hex cand-rgb)
                   cand-rgb)
                 (if pick-lo?
                   (recur (dec lo) hi)
                   (recur lo (inc hi))))))))))))

(defn get-contrast-text
  "Pick black or white text for a background. Returns a hex string.

   Returns white when white meets the level on the background, black when
   only black does, and whichever has more contrast when neither does.
   White comes first because white text on a mid-tone brand color is the
   usual design choice. Material UI and Bootstrap use the same rule.

   level is :aa (4.5:1, the default), :aa-large (3:1) or :aaa (7:1), as
   for accessible?. Pass :aa-large when the text is large, such as a
   heading: it keeps white on mid-tones where :aa needs black.

   (get-contrast-text \"#3498db\")            ;=> \"#000000\", at 6.66:1
   (get-contrast-text \"#3498db\" :aa-large)  ;=> \"#ffffff\", at 3.15:1"
  ([background-color] (get-contrast-text background-color :aa))
  ([background-color level]
   (let [threshold (contrast-threshold level)
         bg-lum (luminance background-color)
         white-ratio (contrast-ratio-from-luminances bg-lum 1.0)
         black-ratio (contrast-ratio-from-luminances bg-lum 0.0)]
     (cond
       (>= white-ratio threshold) "#ffffff"
       (>= black-ratio threshold) "#000000"
       (> white-ratio black-ratio) "#ffffff"
       :else "#000000"))))

;; =============================================================================
;; Color Harmony and Palettes
;; =============================================================================

(defn complementary
  "Get the complementary color"
  [color]
  (adjust-hue color 180))

(defn triadic
  "Get triadic colors (two colors that form a triangle on the color wheel)"
  [color]
  [(adjust-hue color 120)
   (adjust-hue color 240)])

(defn tetradic
  "Get tetradic colors (three colors that form a square on the color wheel)"
  [color]
  [(adjust-hue color 90)
   (adjust-hue color 180)
   (adjust-hue color 270)])

(defn analogous
  "Generate analogous colors"
  ([color] (analogous color 3 30))
  ([color count] (analogous color count 30))
  ([color count angle]
   (let [count (or count 3)
         angle (or angle 30)]
     (map #(adjust-hue color (* % angle)) (range 1 (inc count))))))

(defn monochromatic
  "Generate a monochromatic palette: the hue of `color` at lightness from
   20 to 80, dark to light. Saturation follows the base color, from its
   own for the darkest step down to three quarters of it for the lightest,
   so a gray gives grays and a muted color a muted palette."
  ([color] (monochromatic color 5))
  ([color count]
   (let [count (or count 5)
         [h s] (hsl-coords color)
         variations (for [i (range count)
                          :let [factor (/ i (max 1 (dec count)))
                                new-l (+ 20 (* 60 factor))
                                new-s (* s (- 1 (* 0.25 factor)))]]
                      (if (string? color)
                        (hsl->hex [h new-s new-l])
                        (hsl->rgb [h new-s new-l])))]
     variations)))

(defn split-complementary
  "Get split-complementary colors"
  ([color] (split-complementary color 30))
  ([color angle]
   (let [angle (or angle 30)]
     [(adjust-hue color (- 180 angle))
      (adjust-hue color (+ 180 angle))])))

;; =============================================================================
;; Advanced Palette Generation
;; =============================================================================

(defn random-color
  "Generate a random color"
  []
  (rgb->hex [(rand-int 256) (rand-int 256) (rand-int 256)]))

(defn generate-palette
  "Generate a color palette using various strategies"
  ([strategy base-color] (generate-palette strategy base-color {}))
  ([strategy base-color options]
   (case strategy
     :monochromatic (monochromatic base-color (:count options 5))
     :analogous (analogous base-color (:count options 3) (:angle options 30))
     :triadic (triadic base-color)
     :tetradic (tetradic base-color)
     :complementary [(complementary base-color)]
     :split-complementary (split-complementary base-color
                                               (:angle options 30))
     :random (repeatedly (:count options 5) random-color)
     [base-color])))

;; =============================================================================
;; Accessible Design Tokens
;; =============================================================================

(declare tint shade tone dark?)

(defn- better-contrast-color
  [background color1 color2]
  (if (>= (raw-contrast-ratio background color1)
          (raw-contrast-ratio background color2))
    color1
    color2))

(defn- accessible-color
  [background preferred-color level]
  (if (accessible? background preferred-color level)
    (->hex preferred-color)
    (or (some-> (find-accessible-color background preferred-color level) ->hex)
        (better-contrast-color background "#000000" "#ffffff"))))

(defn- best-text-contrast
  "The highest contrast any text color can have on `background`: that of
   black or of white, whichever is greater."
  [background]
  (let [bg-lum (luminance background)]
    (max (contrast-ratio-from-luminances bg-lum 0.0)
         (contrast-ratio-from-luminances bg-lum 1.0))))

(defn- readable-surface
  "Move a generated surface toward `toward`, in small steps, until some
   text color can meet `level` on it. Returns the surface unchanged when
   one already can.

   Backgrounds with a relative luminance between about 0.1 and 0.3 are too
   dark for black text and too light for white text to reach 7:1, so no
   text color meets AAA on them."
  [surface toward level]
  (let [threshold (contrast-threshold level)]
    (loop [surface (->hex surface)
           steps 0]
      (if (or (>= (best-text-contrast surface) threshold) (= steps 24))
        surface
        (recur (mix surface toward 0.08) (inc steps))))))

(defn- theme-scale
  [base-color]
  (let [steps [[:50 tint 0.95] [:100 tint 0.9] [:200 tint 0.75]
               [:300 tint 0.6] [:400 tint 0.35] [:500 identity 0.0]
               [:600 shade 0.15] [:700 shade 0.3] [:800 shade 0.45]
               [:900 shade 0.6]]]
    (into (array-map)
          (map (fn [[k f amount]]
                 [k (if (= :500 k)
                      (->hex base-color)
                      (->hex (f base-color amount)))])
               steps))))

(defn accessible-theme
  "Generate WCAG-aware design tokens from a single brand color.

  Options:
  - `:mode`  `:light` or `:dark` (default `:light`)
  - `:level` `:aa`, `:aa-large`, or `:aaa` (default `:aa`)

  Throws for any other mode or level.

  Returns a map of hex color tokens for app UIs. Each `:on-*` token is a
  foreground color for the token it is named after.

  `:on-background`, `:on-surface` and `:on-muted` always meet the requested
  level: those surfaces are generated, and are chosen so that they can.

  `:primary` is the brand color as given, and `:secondary` and `:accent`
  are hue rotations of it. Their `:on-*` tokens meet `:aa` and `:aa-large`
  for every color. No text color reaches `:aaa` (7:1) on a mid-tone
  background, one with a relative luminance between about 0.1 and 0.3; for
  those the `:on-*` token is black or white, whichever has more contrast.
  Check a pair with `accessible?` when you need the guarantee."
  ([base-color] (accessible-theme base-color {}))
  ([base-color options]
   (let [mode (or (:mode options) :light)
         level (or (:level options) :aa)
         _ (when-not (#{:light :dark} mode)
             (throw (ex-info "Unknown theme mode. Use :light or :dark"
                             {:mode mode
                              :expected #{:light :dark}})))
         light? (= mode :light)
         base (->hex base-color)
         background (if light? (tint base 0.96) (shade base 0.88))
         surface (if light? (tint base 0.9) (shade base 0.78))
         muted (readable-surface (if light?
                                   (tone (tint base 0.82) 0.45)
                                   (tone (shade base 0.65) 0.35))
                                 (if light? "#ffffff" "#000000")
                                 level)
         primary base
         secondary (->hex (adjust-hue base 35))
         accent (->hex (complementary base))
         ring (accessible-color background (adjust-hue base 65) :aa-large)]
     {:mode mode
      :level level
      :scale (theme-scale base)
      :background (->hex background)
      :on-background (accessible-color background
                                       (if light? "#111827" "#f9fafb")
                                       level)
      :surface (->hex surface)
      :on-surface (accessible-color surface
                                    (if light? "#111827" "#f9fafb")
                                    level)
      :muted (->hex muted)
      :on-muted (accessible-color muted
                                  (if light? "#374151" "#e5e7eb")
                                  level)
      :primary primary
      :on-primary (get-contrast-text primary level)
      :secondary secondary
      :on-secondary (get-contrast-text secondary level)
      :accent accent
      :on-accent (get-contrast-text accent level)
      :border (if light? (shade background 0.12) (tint background 0.16))
      :focus-ring ring})))

(defn theme->css-vars
  "Convert an `accessible-theme` map to CSS custom properties.

  By default variables use the `--ct-` prefix. Pass `:prefix` to override it."
  ([theme] (theme->css-vars theme {}))
  ([theme options]
   (let [prefix (:prefix options "--ct-")
         scale (:scale theme)
         top-level (dissoc theme :scale :mode :level)]
     (into {}
           (concat
            (map (fn [[k v]] [(str prefix (name k)) v]) top-level)
            (map (fn [[k v]] [(str prefix "scale-" (name k)) v]) scale))))))

;; =============================================================================
;; Color Distance and Similarity
;; =============================================================================

(defn color-distance
  "Calculate Euclidean distance between two colors in RGB space"
  [color1 color2]
  (let [[r1 g1 b1] (->rgb color1)
        [r2 g2 b2] (->rgb color2)]
    (Math/sqrt (+ (Math/pow (- r2 r1) 2)
                  (Math/pow (- g2 g1) 2)
                  (Math/pow (- b2 b1) 2)))))

(defn similar?
  "Check if two colors are similar within a threshold"
  ([color1 color2] (similar? color1 color2 50))
  ([color1 color2 threshold]
   (<= (color-distance color1 color2) (or threshold 50))))

;; =============================================================================
;; Utility Functions for Color Names
;; =============================================================================

(def ^:private color-name-rgbs
  (mapv (fn [[color-name hex-val]]
          (let [[r g b] (hex->rgb hex-val)]
            [color-name r g b]))
        color-names))

(defn- rgb->name
  [[r g b]]
  (first
   (reduce (fn [[_ best-dist :as best] [color-name nr ng nb]]
             (let [dr (- nr r)
                   dg (- ng g)
                   db (- nb b)
                   dist (+ (* dr dr) (* dg dg) (* db db))]
               (if (< dist best-dist)
                 [color-name dist]
                 best)))
           [nil ##Inf]
           color-name-rgbs)))

(defn name->hex
  "Convert CSS Color 4 color name (or \"transparent\") to hex, ignoring case."
  [color-name]
  (when (string? color-name)
    (let [k (str/lower-case color-name)]
      (or (get color-names k)
          (when (= k "transparent") "#00000000")))))

(defn hex->name
  "Find closest color name for a hex color (approximate)"
  [hex]
  (rgb->name (hex->rgb hex)))

(defn ->name
  "Find closest color name for a color"
  [color]
  (rgb->name (->rgb color)))

;; =============================================================================
;; Color Temperature and Warmth
;; =============================================================================

(defn warm?
  "Check if a color is warm (red/orange/yellow family)"
  [color]
  (let [[h] (hsl-coords color)]
    (or (<= 0 h 60) (<= 300 h 360))))

(defn cool?
  "Check if a color is cool (blue/green/purple family)"
  [color]
  (not (warm? color)))

(defn temperature
  "Get color temperature as a keyword"
  [color]
  (if (warm? color) :warm :cool))

;; =============================================================================
;; Color Analysis
;; =============================================================================

(defn brightness
  "Calculate perceived brightness of a color (0-255)"
  [color]
  (let [[r g b] (->rgb color)]
    (round-int (+ (* 0.299 r) (* 0.587 g) (* 0.114 b)))))

(defn dark?
  "Check if a color is dark"
  [color]
  (< (brightness color) 128))

(defn light?
  "Check if a color is light"
  [color]
  (not (dark? color)))

(defn vibrant?
  "Check if a color is vibrant (high saturation)"
  ([color] (vibrant? color 60))
  ([color threshold]
   (let [threshold (or threshold 60)
         [_ s] (hsl-coords color)]
     (> s threshold))))

(defn muted?
  "Check if a color is muted (low saturation)"
  ([color] (muted? color 60))
  ([color threshold] (not (vibrant? color (or threshold 60)))))

;; =============================================================================
;; Color Blending Modes
;; =============================================================================

(defn- blend-channel
  "Apply a blend function to a single color channel"
  [base overlay blend-fn]
  (-> (blend-fn (/ base 255.0) (/ overlay 255.0))
      (* 255)
      (clamp 0 255)
      round-int))

(defn blend-multiply
  "Blend two colors using multiply mode (darkens)"
  [base-color overlay-color]
  (let [[r1 g1 b1] (->rgb base-color)
        [r2 g2 b2] (->rgb overlay-color)
        blend-fn (fn [a b] (* a b))
        result [(blend-channel r1 r2 blend-fn)
                (blend-channel g1 g2 blend-fn)
                (blend-channel b1 b2 blend-fn)]]
    (cond
      (record? base-color) (color-from-rgb result)
      (string? base-color) (rgb->hex result)
      (vector? base-color) result)))

(defn blend-screen
  "Blend two colors using screen mode (lightens)"
  [base-color overlay-color]
  (let [[r1 g1 b1] (->rgb base-color)
        [r2 g2 b2] (->rgb overlay-color)
        blend-fn (fn [a b] (- 1 (* (- 1 a) (- 1 b))))
        result [(blend-channel r1 r2 blend-fn)
                (blend-channel g1 g2 blend-fn)
                (blend-channel b1 b2 blend-fn)]]
    (cond
      (record? base-color) (color-from-rgb result)
      (string? base-color) (rgb->hex result)
      (vector? base-color) result)))

(defn blend-overlay
  "Blend two colors using overlay mode (combines multiply and screen)"
  [base-color overlay-color]
  (let [[r1 g1 b1] (->rgb base-color)
        [r2 g2 b2] (->rgb overlay-color)
        blend-fn (fn [a b]
                   (if (< a 0.5)
                     (* 2 a b)
                     (- 1 (* 2 (- 1 a) (- 1 b)))))
        result [(blend-channel r1 r2 blend-fn)
                (blend-channel g1 g2 blend-fn)
                (blend-channel b1 b2 blend-fn)]]
    (cond
      (record? base-color) (color-from-rgb result)
      (string? base-color) (rgb->hex result)
      (vector? base-color) result)))

;; =============================================================================
;; Color Shades and Tints
;; =============================================================================

(defn tint
  "Create a tint by mixing color with white (lightens while preserving hue)"
  [color amount]
  (mix color "#ffffff" amount))

(defn shade
  "Create a shade by mixing color with black (darkens while preserving hue)"
  [color amount]
  (mix color "#000000" amount))

(defn tone
  "Create a tone by mixing color with gray (reduces saturation)"
  [color amount]
  (mix color "#808080" amount))

(defn tints
  "Generate a series of tints (color mixed with white)"
  ([color] (tints color 5))
  ([color count]
   (let [count (or count 5)]
     (for [i (range 1 (inc count))]
       (tint color (/ i count))))))

(defn shades
  "Generate a series of shades (color mixed with black)"
  ([color] (shades color 5))
  ([color count]
   (let [count (or count 5)]
     (for [i (range 1 (inc count))]
       (shade color (/ i count))))))

(defn tones
  "Generate a series of tones (color mixed with gray)"
  ([color] (tones color 5))
  ([color count]
   (let [count (or count 5)]
     (for [i (range 1 (inc count))]
       (tone color (/ i count))))))

;; =============================================================================
;; Alpha Blending and Compositing
;; =============================================================================

(def ^:private blend-decimal-places
  "Decimal places alpha-blend gives a translucent string unless the caller
   picks a precision. Blending computes channels such as 179.857142857...,
   and a CSS string is output, so it is rounded like output."
  3)

(defn- rounded-by-default
  "Round CSS output to blend-decimal-places unless `options` already pick a
   precision. Adding the default to :significant-digits would make the
   pair ambiguous."
  [options]
  (cond-> options
    (every? #(nil? (% options)) [:decimal-places :significant-digits])
    (assoc :decimal-places blend-decimal-places)))

(defn alpha-blend
  "Blend two colors with alpha compositing (overlay on top of base).
   Vectors keep fractional channels. Hex and Color results quantize once
   to 8 bits. Translucent strings use CSS rgba(), rounded to 3 decimal
   places; options may contain :decimal-places or :significant-digits to
   choose another precision."
  ([base-color overlay-color] (alpha-blend base-color overlay-color {}))
  ([base-color overlay-color options]
   (let [base-rgba (->rgba base-color)
         overlay-rgba (->rgba overlay-color)
         [r1 g1 b1 a1] (mapv inexact base-rgba)
         [r2 g2 b2 a2] (mapv inexact overlay-rgba)
         ;; Alpha compositing formula
         a-out (+ a2 (* a1 (- 1 a2)))
         blend-channel (fn [c1 c2]
                         (if (zero? a-out)
                           0
                           (/ (+ (* c2 a2) (* c1 a1 (- 1 a2))) a-out)))
         ;; Floating-point error can move a blended channel past 255.
         result (clamp-rgb [(blend-channel r1 r2)
                            (blend-channel g1 g2)
                            (blend-channel b1 b2)])]
     (cond
       (or (record? base-color) (record? overlay-color))
       (color-from-rgba (conj (mapv round-int result) a-out))

       (string? base-color)
       (if (== a-out 1)
         (rgb->hex result)
         (css-rgba (conj result a-out) (rounded-by-default options)))

       (vector? base-color) (conj result a-out)))))

(defn with-alpha
  "Set alpha channel of a color. For translucent string output, options
   accepts :decimal-places or :significant-digits as with ->css."
  ([color alpha] (with-alpha color alpha {}))
  ([color alpha options]
   {:pre [(and (>= alpha 0) (<= alpha 1))]}
   (let [[r g b] (->rgb color)
         alpha (inexact alpha)]
     (cond
       (record? color) (->color r g b alpha)
       (string? color) (if (== alpha 1)
                         (rgb->hex [r g b])
                         (css-rgba [r g b alpha] options))
       (vector? color) [r g b alpha]))))

;; =============================================================================
;; Color Interpolation
;; =============================================================================

(defn interpolate
  "Interpolate between multiple colors at given position (0-1).
   Can use different color spaces: :rgb (default), :hsl, or :hsv.
   Working coordinates and vector results keep full precision. Hex and
   Color results quantize once to 8-bit channels."
  ([colors position] (interpolate colors position :rgb))
  ([colors position color-space]
   (let [position (inexact position)
         color-space (or color-space :rgb)
         n (count colors)
         _ (when (< n 2)
             (throw (ex-info "Need at least 2 colors to interpolate"
                             {:colors colors})))
         ;; Calculate which segment and position within segment
         segment-size (/ 1.0 (dec n))
         segment-idx (min (dec n) (int (/ position segment-size)))
         segment-pos (/ (- position (* segment-idx segment-size)) segment-size)
         color1 (nth colors segment-idx)
         color2 (nth colors (min (inc segment-idx) (dec n)))

         ;; Convert to working color space
         [c1 c2] (case color-space
                   :hsl [(rgb->hsl-coords (->rgb color1))
                         (rgb->hsl-coords (->rgb color2))]
                   :hsv [(rgb->hsv-coords (->rgb color1))
                         (rgb->hsv-coords (->rgb color2))]
                   :rgb [(->rgb color1) (->rgb color2)])

         ;; Interpolate each component
         interpolated (mapv (fn [v1 v2]
                              (+ v1 (* (- v2 v1) segment-pos)))
                            c1 c2)

         ;; Handle hue interpolation specially (shortest path around circle)
         interpolated (if (#{:hsl :hsv} color-space)
                        (let [[h1] c1
                              [h2] c2
                              ;; Find shortest hue path
                              diff (- h2 h1)
                              diff (cond
                                     (> diff 180) (- diff 360)
                                     (< diff -180) (+ diff 360)
                                     :else diff)
                              h-interp (mod (+ h1 (* diff segment-pos)) 360)]
                          [h-interp
                           (nth interpolated 1)
                           (nth interpolated 2)])
                        interpolated)

         ;; Convert back to original format
         ;; These spaces stay in sRGB; clamp floating-point boundary noise.
         result (clamp-rgb
                 (case color-space
                   :hsl (hsl->rgb-coords interpolated)
                   :hsv (hsv->rgb-coords interpolated)
                   :rgb interpolated))]

     (cond
       (every? color? colors) (color-from-rgb (mapv round-coord result))
       (every? string? colors) (rgb->hex (mapv round-coord result))
       :else result))))

(defn gradient
  "Generate a gradient with n steps between colors"
  ([colors steps] (gradient colors steps :rgb))
  ([colors steps color-space]
   (let [color-space (or color-space :rgb)]
     (if (= steps 1)
       (take 1 colors)
       (for [i (range steps)]
         (interpolate colors (/ i (dec steps)) color-space))))))

;; =============================================================================
;; Perceptual Color Difference (Delta E)
;; =============================================================================

(defn- rgb->xyz
  "CIE 1931 XYZ of an sRGB vector, with the Y of white at 1. The matrix
   follows from the sRGB primaries and the D65 white point; its rows sum
   to that white, [0.95047 1.0 1.08883]. The 4-digit matrix printed in
   IEC 61966-2-1 puts Lab values off by up to 0.02."
  [rgb]
  (let [[r g b] (map #(to-linear-rgb (/ % 255.0)) rgb)]
    [(+ (* 0.4124564 r) (* 0.3575761 g) (* 0.1804375 b))
     (+ (* 0.2126729 r) (* 0.7151522 g) (* 0.0721750 b))
     (+ (* 0.0193339 r) (* 0.1191920 g) (* 0.9503041 b))]))

(def ^:private lab-white
  "XYZ of sRGB white, the D65 reference for rgb->lab. Taken from rgb->xyz
   instead of the published [0.95047 1.0 1.08883] so that white and grays
   are exactly neutral: the Y row of the matrix sums to 1.0000001."
  (rgb->xyz [255 255 255]))

(def ^:private lab-epsilon
  "Below this the Lab transfer function is linear. CIE's exact 216/24389;
   the 1976 text printed 0.008856."
  (/ 216.0 24389.0))

(def ^:private lab-kappa
  "Slope of the linear part. CIE's exact 24389/27; the 1976 text printed
   903.3, which leaves a step where the two parts meet."
  (/ 24389.0 27.0))

(defn rgb->lab
  "Convert RGB to LAB color space (CIE L*a*b*), relative to the D65 white
   point. CSS lab() uses D50, so these are not CSS values."
  [rgb]
  (let [f (fn [t]
            (if (> t lab-epsilon)
              (Math/cbrt t)
              (/ (+ (* lab-kappa t) 16.0) 116.0)))
        [fx fy fz] (map #(f (/ %1 %2)) (rgb->xyz rgb) lab-white)
        l (- (* 116 fy) 16)
        a (* 500 (- fx fy))
        b (* 200 (- fy fz))]
    [l a b]))

(defn delta-e
  "Calculate perceptual color difference using CIE76 Delta E formula.
   Returns a value where < 1.0 is imperceptible, 1-2 is barely perceptible,
   2-10 is noticeable, > 10 is very different"
  [color1 color2]
  (let [[l1 a1 b1] (rgb->lab (->rgb color1))
        [l2 a2 b2] (rgb->lab (->rgb color2))]
    (Math/sqrt (+ (Math/pow (- l2 l1) 2)
                  (Math/pow (- a2 a1) 2)
                  (Math/pow (- b2 b1) 2)))))

(defn perceptually-similar?
  "Check if two colors are perceptually similar using Delta E.
   Default threshold of 2.3 is the JND (Just Noticeable Difference)"
  ([color1 color2] (perceptually-similar? color1 color2 2.3))
  ([color1 color2 threshold]
   (<= (delta-e color1 color2) (or threshold 2.3))))

;; =============================================================================
;; Color Temperature (Kelvin)
;; =============================================================================

(defn kelvin->rgb
  "Convert color temperature in Kelvin to RGB.
   Valid range: 1000K - 40000K. Based on Tanner Helland's algorithm."
  [kelvin]
  (if (<= 1000 kelvin 40000)
    (let [temp (/ kelvin 100.0)
          ;; Calculate red
          r (if (<= temp 66)
              255
              (clamp (* 329.698727446
                        (Math/pow (- temp 60) -0.1332047592))
                     0 255))
          ;; Calculate green
          g (if (<= temp 66)
              (let [g-calc (* 99.4708025861 (Math/log temp))]
                (* 255 (clamp (/ (- g-calc 161.1195681661) 255) 0 1)))
              (clamp (* 288.1221695283
                        (Math/pow (- temp 60) -0.0755148492))
                     0 255))
          ;; Calculate blue
          b (cond
              (>= temp 66) 255
              (<= temp 19) 0
              :else (let [b-calc (- temp 10)]
                      (* 255 (clamp (/ (- (* 138.5177312231 (Math/log b-calc))
                                          305.0447927307)
                                       255) 0 1))))]
      [(round-int r) (round-int g) (round-int b)])
    (throw (ex-info "Kelvin value out of range (1000K - 40000K)" {:kelvin kelvin}))))

(defn kelvin->hex
  "Convert color temperature in Kelvin to hex color"
  [kelvin]
  (rgb->hex (kelvin->rgb kelvin)))

(defn kelvin->color
  "Convert color temperature in Kelvin to Color record"
  [kelvin]
  (color-from-rgb (kelvin->rgb kelvin)))

(defn- rgb->xy
  "CIE 1931 xy chromaticity of an sRGB vector, or nil for black."
  [rgb]
  (let [[x y z] (rgb->xyz rgb)
        sum (+ x y z)]
    (when (pos? sum)
      [(/ x sum) (/ y sum)])))

(defn- planckian-uv
  "CIE 1960 uv of a black body at `kelvin`, using Krystek's 1985
   approximation, which holds from 1000 K to 15000 K."
  [kelvin]
  (let [t kelvin
        t2 (* t t)]
    [(/ (+ 0.860117757 (* 1.54118254e-4 t) (* 1.28641212e-7 t2))
        (+ 1 (* 8.42420235e-4 t) (* 7.08145163e-7 t2)))
     (/ (+ 0.317398726 (* 4.22806245e-5 t) (* 4.20481691e-8 t2))
        (+ 1 (* -2.89741816e-5 t) (* 1.61456053e-7 t2)))]))

(def ^:private max-duv
  "Distance from the black-body curve, in CIE 1960 uv, beyond which a
   correlated color temperature is meaningless."
  0.05)

(defn rgb->kelvin
  "Approximate the correlated color temperature of an sRGB color in Kelvin.

   Converts to CIE 1931 xy chromaticity and applies McCamy's formula, which
   is accurate to a few tens of kelvin from about 2000 K to 12500 K. Returns
   nil for black, for colors more than 0.05 from the black-body curve in CIE
   1960 uv (Duv), and for results outside 1000 K to 40000 K. Saturated
   colors such as pure red have no meaningful temperature."
  [rgb]
  (when-let [[x y] (rgb->xy rgb)]
    (let [n (/ (- x 0.3320) (- 0.1858 y))
          cct (+ (* 449 n n n) (* 3525 n n) (* 6823.3 n) 5520.33)
          denom (+ (* -2 x) (* 12 y) 3)
          [u v] [(/ (* 4 x) denom) (/ (* 6 y) denom)]
          [u-t v-t] (planckian-uv (clamp cct 1000 15000))
          duv (Math/sqrt (+ (* (- u u-t) (- u u-t))
                            (* (- v v-t) (- v v-t))))]
      (when (and (<= duv max-duv) (<= 1000 cct 40000))
        (round cct 0)))))

;; =============================================================================
;; Oklab
;; =============================================================================

(defn rgb->oklab
  "Convert an sRGB vector [r g b], with channels from 0 to 255, to Oklab.
   Returns [l a b] without rounding: l uses a 0-1 lightness scale;
   a runs from green (negative) to red (positive), and b from blue
   (negative) to yellow (positive). Linearizes sRGB before conversion.
   Checks valid-rgb? with an assertion precondition.
   Use ->rgb first for hex strings, CSS strings, or Color records.
   Formula taken from https://bottosson.github.io/posts/oklab/."
  [rgb]
  {:pre [(valid-rgb? rgb)]}
  (let [rgb01 (map #(/ % 255.0) rgb)
        ;; Convert to linear RGB
        [r-lin g-lin b-lin] (map to-linear-rgb rgb01)
        l-root (Math/cbrt (+ (* 0.4122214708 r-lin)
                             (* 0.5363325363 g-lin)
                             (* 0.0514459929 b-lin)))
        m-root (Math/cbrt (+ (* 0.2119034982 r-lin)
                             (* 0.6806995451 g-lin)
                             (* 0.1073969566 b-lin)))
        s-root (Math/cbrt (+ (* 0.0883024619 r-lin)
                             (* 0.2817188376 g-lin)
                             (* 0.6299787005 b-lin)))
        l (- (+ (* 0.2104542553 l-root) (* 0.7936177850 m-root))
             (* 0.0040720468 s-root))
        a (+ (- (* 1.9779984951 l-root) (* 2.4285922050 m-root))
             (* 0.4505937099 s-root))
        b (- (+ (* 0.0259040371 l-root) (* 0.7827717662 m-root))
             (* 0.8086757660 s-root))]
    [l a b]))

(defn- to-gamma-rgb
  "Apply sRGB gamma encoding to a linear channel, the inverse of
   to-linear-rgb. Extends the curve symmetrically to negative values, as CSS
   Color 4 does, so out-of-gamut channels keep their sign."
  [c]
  (let [abs-c (Math/abs (double c))]
    (if (<= abs-c 0.0031308)
      (* 12.92 c)
      (cond-> (- (* 1.055 (Math/pow abs-c (/ 1 2.4))) 0.055)
        (neg? c) -))))

(defn- valid-oklab?
  [oklab]
  (and (vector? oklab)
       (= 3 (count oklab))
       (every? finite? oklab)))

(defn oklab
  "Create an Oklab record from Oklab coordinates, with alpha from 0 to 1
   that defaults to 1.0. The fields are :L, :a, :b and :alpha; :a is the
   green-red axis, not alpha as on Color. Checks the input with an
   assertion precondition."
  ([l a b] (oklab l a b 1.0))
  ([l a b alpha]
   {:pre [(valid-oklab? [l a b]) (number? alpha) (<= 0 alpha 1)]}
   (->Oklab l a b (double alpha))))

(defn- oklab-coords
  "Return [l a b] for an Oklab record, dropping alpha, or for a vector.
   Checks the shape with an assertion."
  [oklab]
  (let [lab (cond-> oklab
              (instance? Oklab oklab) ((juxt :L :a :b)))]
    (assert (valid-oklab? lab) "Oklab must be a record or [l a b]")
    lab))

(defn oklab->rgb
  "Convert Oklab coordinates [l a b], or an Oklab record, to an sRGB vector
   [r g b] on the 0 to 255 scale. The inverse of rgb->oklab. A record's
   alpha is dropped; use ->rgb-space to keep it.

   Returns unrounded floats and does not clamp. Colors outside the sRGB
   gamut produce channels below 0 or above 255; check with in-gamut?. Use
   clamp-rgb before ->hex or color. The full-precision option on color
   preserves fractional channels; its default still truncates them.

   The matrices are the exact inverses of the ones rgb->oklab uses, so
   (oklab->rgb (rgb->oklab rgb)) returns rgb to within float error. Checks
   the input shape with an assertion precondition."
  [oklab]
  (let [[l a b] (oklab-coords oklab)
        l-root (+ (* 0.9999999984505198 l)
                  (* 0.39633779217376786 a)
                  (* 0.2158037580607588 b))
        m-root (+ (* 1.0000000088817609 l)
                  (* -0.10556134232365635 a)
                  (* -0.06385417477170591 b))
        s-root (+ (* 1.0000000546724108 l)
                  (* -0.08948418209496575 a)
                  (* -1.2914855378640917 b))
        lms [(* l-root l-root l-root)
             (* m-root m-root m-root)
             (* s-root s-root s-root)]
        linear-rgb (map (fn [[x y z]]
                          (let [[lc mc sc] lms]
                            (+ (* x lc) (* y mc) (* z sc))))
                        [[4.076741661347994
                          -3.3077115904081933
                          0.2309699287294279]
                         [-1.268438004092176
                          2.6097574006633715
                          -0.3413193963102196]
                         [-0.004196086541837109
                          -0.7034186144594496
                          1.7076147009309448]])]
    (mapv #(* 255.0 (to-gamma-rgb %)) linear-rgb)))

(def ^:private gamut-tolerance
  "Allowed error, on the 0 to 255 scale, before a channel counts as out of
   gamut. The 10-digit Oklab constants put sRGB white at l = 0.99999999,
   so [1 0 0] lands 3e-5 above 255; this tolerance keeps it in gamut."
  1e-4)

(defn in-gamut?
  "Check whether Oklab coordinates [l a b], or an Oklab record, fall inside
   the sRGB gamut, so that oklab->rgb returns every channel between 0 and
   255. Allows a small tolerance for float error, so colors converted from
   valid RGB stay in gamut."
  [oklab]
  (every? #(<= (- gamut-tolerance) % (+ 255 gamut-tolerance))
          (oklab->rgb oklab)))

(defn oklab->hex
  "Convert Oklab coordinates [l a b], or an Oklab record, to a hex string.
   Clamps channels outside the sRGB gamut with clamp-rgb, then rounds each
   to 8 bits. A record's alpha is dropped."
  [oklab]
  (rgb->hex (clamp-rgb (oklab->rgb oklab))))

;; =============================================================================
;; OKLCh
;; =============================================================================

(def ^:private achromatic-chroma
  "Chroma below which a color counts as gray and its hue as 0. Grays
   converted from sRGB carry float noise around 2e-8."
  1e-6)

(defn- valid-oklch?
  [oklch]
  (and (valid-oklab? oklch)
       (not (neg? (second oklch)))))

(defn oklab->oklch
  "Convert Oklab coordinates [l a b], or an Oklab record, to OKLCh [l c h],
   the polar form: l is unchanged, c is chroma (0 and up) and h is hue in
   degrees, from 0 up to 360. Colors with chroma below 1e-6 get hue 0; CSS
   calls that hue `none`. Returns unrounded values. A record's alpha is
   dropped."
  [oklab]
  (let [[l a b] (oklab-coords oklab)
        c (Math/sqrt (+ (* a a) (* b b)))
        h (if (< c achromatic-chroma)
            0.0
            ;; Adding 0.0 turns -0.0 into 0.0.
            (+ 0.0 (mod (* (Math/atan2 b a) (/ 180.0 Math/PI)) 360.0)))]
    [(double l) c h]))

(defn oklch->oklab
  "Convert OKLCh [l c h] to Oklab coordinates [l a b]. Hue is in degrees
   and wraps, so -30 and 330 give the same color. Chroma must not be
   negative."
  [oklch]
  {:pre [(valid-oklch? oklch)]}
  (let [[l c h] oklch
        radians (* h (/ Math/PI 180.0))]
    [(double l) (* c (Math/cos radians)) (* c (Math/sin radians))]))

(defn rgb->oklch
  "Convert an sRGB vector [r g b], with channels from 0 to 255, to OKLCh
   [l c h]. See rgb->oklab and oklab->oklch."
  [rgb]
  (oklab->oklch (rgb->oklab rgb)))

(defn oklch->rgb
  "Convert OKLCh [l c h] to an sRGB vector on the 0 to 255 scale. Returns
   unrounded, unclamped channels, like oklab->rgb."
  [oklch]
  (oklab->rgb (oklch->oklab oklch)))

(defn oklch->hex
  "Convert OKLCh [l c h] to a hex string, clamping colors outside the sRGB
   gamut like oklab->hex."
  [oklch]
  (oklab->hex (oklch->oklab oklch)))

;; =============================================================================
;; Colorspace implementations
;; =============================================================================

(defn- snap-channel
  "Round `x` to a whole number when float error leaves it within 1e-9 of
   one, so an 8-bit channel survives a round trip through Oklab."
  [x]
  (let [x (double x)
        n (Math/round x)]
    (if (< (Math/abs (- x n)) 1e-9) n x)))

(extend-protocol Colorspace
  Oklab
  (->rgb-space [ths]
    (let [rgb (oklab->rgb ths)]
      (when-not (every? finite? rgb)
        (throw (ex-info "Oklab coordinates are too large to convert"
                        {:oklab ths})))
      (color (conj (mapv snap-channel (clamp-rgb rgb)) (:alpha ths))
             {:full-precision? true})))
  (->oklab-space [ths] ths)

  Color
  (->rgb-space [ths] ths)
  (->oklab-space [c]
    (let [[l a b] (rgb->oklab (->rgb c))]
      (->Oklab l a b (:a c))))

  #?(:clj String :cljs string)
  (->rgb-space [ths]
    (color ths {:full-precision? true}))
  (->oklab-space [ths]
    (->oklab-space (->rgb-space ths))))
