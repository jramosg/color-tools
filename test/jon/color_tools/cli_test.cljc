(ns jon.color-tools.cli-test
  (:require
   #?(:clj [clojure.edn :as reader] :cljs [cljs.reader :as reader])
   [clojure.string :as str]
   [clojure.test :refer [are deftest is testing]]
   [jon.color-tools :as ct]
   [jon.color-tools.cli :as cli]
   [jon.color-tools.cli.commands :as commands]))

(defn- run
  "Run the CLI with `args`. A map as the first argument sets :stdin text,
   :tty? and :env."
  [& args]
  (let [[process args] (if (map? (first args))
                         [(first args) (rest args)]
                         [{} args])]
    (cli/run (vec args)
             {:stdin (constantly (:stdin process ""))
              :tty? (:tty? process false)
              :env (:env process {})})))

(defn- out [& args]
  (let [{:keys [exit out err]} (apply run args)]
    (is (= [0 ""] [exit err]) (str "args: " (pr-str args)))
    out))

(defn- lines [& args]
  (str/split-lines (apply out args)))

(deftest help-and-version-test
  (testing "no arguments, help and --help print the command list"
    (let [help (out)]
      (is (str/starts-with? help (str "color-tools " cli/version)))
      (is (str/includes? help "Usage: color-tools <command>"))
      (is (str/includes? help "Exit codes:"))
      (is (= help (out "help")))
      (is (= help (out "--help")))))
  (testing "completions and the color shorthand have help"
    (is (str/starts-with? (out "help" "completions")
                          "Usage: color-tools completions bash|zsh|fish"))
    (is (= (out "help" "completions") (out "completions" "--help")))
    (is (= (out "help" "info") (out "#3498db" "--help"))))
  (testing "command help lists an overridden global option once"
    (is (= 1 (count (re-seq #"-f, --format" (out "help" "theme"))))))
  (testing "command help, three ways"
    (let [help (out "help" "convert")]
      (is (str/starts-with? help "Usage: color-tools convert COLOR..."))
      (is (str/includes? help "Examples:"))
      (is (str/includes? help "Library functions:"))
      (is (= help (out "convert" "--help")))
      (is (= help (out "-h" "convert")))))
  (testing "help lines fit a terminal"
    (doseq [help (cons (out) (map #(out "help" %) ["convert" "validate"]))
            line (str/split-lines help)]
      (is (<= (count line) 80) line)))
  (testing "version"
    (is (= (str "color-tools " cli/version "\n") (out "--version")))
    (is (= (out "--version") (out "-V")))))

(deftest usage-error-test
  (are [args message]
       (let [{:keys [exit out err]} (apply run args)]
         (and (= 2 exit)
              (= "" out)
              (str/starts-with? err (str "color-tools: " message))))
    ["covert" "#fff"] "unknown command \"covert\"\nDid you mean convert?"
    ["help" "nope"] "unknown command \"nope\""
    ["convert"] "missing COLOR\nUsage: color-tools convert COLOR..."
    ["convert" "nope"] "invalid color \"nope\": not a color\nAccepted colors:"
    ["names" "extra"] "unexpected argument \"extra\""
    ["names" "-"] "unexpected argument \"-\"\nUsage: color-tools names"
    ["lighten" "#fff" "0.1" "-"] "unexpected argument \"-\""
    ["convert" "#fff" "--color" "always" "--no-color"]
    "use --color or --no-color, not both"
    ["completions" "bash" "--mode" "dark"]
    "--mode is not an option of 'completions'"
    ["completions" "bash" "--quiet"] "--quiet is not an option of 'completions'"
    ["convert" "#fff" "--bogus"] "unknown option --bogus\n"
    ["convert" "#fff" "-x"] "unknown option -x\n"
    ["similar" "red" "red" "--threshold" "-1"] "--threshold must be at least 0"
    ["convert" "#fff" "--josn"] "unknown option --josn\nDid you mean --json?"
    ["convert" "#fff" "--to"] "--to needs a value: --to FORMAT"
    ["convert" "#fff" "--to" "cmyk"] "--to must be one of hex, hex8, rgb"
    ["convert" "#fff" "--json=yes"] "--json takes no value"
    ["convert" "#fff" "--as" "hex"] "--as is not an option of 'convert'"
    ["convert" "#fff" "--precision" "x"] "--precision must be a whole number"
    ["convert" "#fff" "--format" "css"] "--format css is not available"
    ["convert" "-" "-"] "only one argument can be - (stdin)"
    ["lighten" "-"] "missing AMOUNT\nUsage: color-tools lighten COLOR AMOUNT"
    ["lighten" "-" "x"] "AMOUNT must be"
    ["lighten" "-" "0.1" "extra"] "unexpected argument \"extra\""
    ["interpolate" "red" "blue" "--at" ","] "--at must be from 0 to 1"
    ["interpolate" "red" "blue" "--at" "0.5,"] "--at must be from 0 to 1"
    ["interpolate" "red" "blue" "--at" ",0.5"] "--at must be from 0 to 1"
    ["convert" "#fff" "--json" "--edn"] "use only one of --format, --json"
    ["convert" "#fff" "-p" "2" "--significant" "2"]
    "use --precision or --significant, not both"))

(deftest color-shorthand-test
  (testing "a color where a command goes means info"
    (is (= (out "info" "#3498db") (out "#3498db")))
    (is (= (out "info" "navy" "rgb(52,152,219)" "--json")
           (out "navy" "rgb(52,152,219)" "--json")))
    (is (= (out {:stdin "#fff\n"} "info" "-") (out {:stdin "#fff\n"} "-"))))
  (testing "a command name wins over a color"
    (is (= "red\n" (out "name" "red"))))
  (testing "anything else is still an unknown command"
    (is (= 2 (:exit (run "nope" "#fff")))))
  (testing "help help is the top-level help"
    (is (= (out "help") (out "help" "help")))))

(deftest option-syntax-test
  (is (= "hsl(0, 0%, 100%)\n" (out "convert" "#fff" "--to" "hsl")))
  (is (= "hsl(0, 0%, 100%)\n" (out "--to=hsl" "convert" "#fff")))
  (is (= "hsl(0, 0%, 100%)\n" (out "convert" "-t" "HSL" "#fff")))
  (testing "-- ends the options"
    (is (= 2 (:exit (run "convert" "--" "--to"))))))

(deftest output-format-test
  (is (= "#ffffff\n" (out "convert" "fff")))
  (is (= "\"#ffffff\"\n" (out "convert" "fff" "--json")))
  (is (= "\"#ffffff\"\n" (out "convert" "fff" "--format" "json")))
  (is (= "[255 255 255]\n" (out "convert" "fff" "--edn" "--to" "rgb")))
  (testing "several inputs give a list"
    (is (= "[\"#ffffff\", \"#000080\"]\n"
           (out "convert" "fff" "navy" "--json"))))
  (testing "rounding"
    (is (= "oklch(0.6531 0.1347 242.6867)\n"
           (out "convert" "#3498db" "--to" "oklch")))
    (is (= "oklch(0.65 0.13 242.69)\n"
           (out "convert" "#3498db" "--to" "oklch" "-p" "2")))
    (is (= "[0.653, 0.135, 243]\n"
           (out "convert" "#3498db" "--to" "oklch" "--significant" "3"
                "--json")))
    (testing "scalar integers stay exact; RGB uses CSS rounding"
      (is (= "255\n" (out "distance" "black" "red" "--significant" "1")))
      (is (= "rgb(50, 200, 200)\n"
             (out "convert" "#3498db" "--to" "rgb" "--significant" "1")))))
  (testing "--quiet prints nothing"
    (is (= "" (out "convert" "fff" "--quiet"))))
  (testing "--quiet does not hide a bad combination of output options"
    (is (= (run "convert" "fff" "--format" "css")
           (run "convert" "fff" "--format" "css" "--quiet")))
    (is (= 2 (:exit (run "theme" "fff" "--format" "css" "--to" "hsv"
                         "--quiet"))))))

(deftest quiet-result-test
  (testing "quiet keeps verdicts, input validation, CSS checks and warnings"
    (doseq [args [["convert" "red" "--to" "oklch"]
                  ["convert" "oklab(0.7 0.4 0.4)"]
                  ["validate" "nope"]
                  ["contrast" "gray" "white" "--level" "aaa"]
                  ["convert" "nope"]
                  ["theme" "-" "--format" "css"]]
            stdin ["" "red\nblue\n"]]
      (is (= (assoc (apply run {:stdin stdin} args) :out "")
             (apply run {:stdin stdin} (conj args "--quiet")))
          (pr-str [args stdin])))))

(deftest swatch-test
  (let [swatch? #(str/includes? (:out %) "\u001b[48;")]
    (testing "off unless stdout is a terminal"
      (is (not (swatch? (run "convert" "fff"))))
      (is (swatch? (run {:tty? true} "convert" "fff"))))
    (testing "--color and --no-color override"
      (is (swatch? (run "convert" "fff" "--color" "always")))
      (is (not (swatch? (run {:tty? true} "convert" "fff" "--no-color"))))
      (is (not (swatch? (run {:tty? true} "convert" "fff" "--color"
                             "never")))))
    (testing "environment"
      (is (not (swatch? (run {:tty? true :env {"NO_COLOR" "1"}}
                             "convert" "fff"))))
      (is (not (swatch? (run {:tty? true :env {"TERM" "dumb"}}
                             "convert" "fff"))))
      (is (swatch? (run {:env {"FORCE_COLOR" "1"}} "convert" "fff")))
      (is (swatch? (run {:env {"NO_COLOR" "1"}}
                        "convert" "fff" "--color" "always"))))
    (testing "24-bit color only when the terminal says so"
      (is (str/includes?
           (:out (run {:tty? true :env {"COLORTERM" "truecolor"}}
                      "convert" "#3498db"))
           "\u001b[48;2;52;152;219m"))
      (is (str/includes? (:out (run {:tty? true} "convert" "#3498db"))
                         "\u001b[48;5;68m")))
    (testing "never in structured output"
      (is (not (swatch? (run "convert" "fff" "--json" "--color"
                             "always")))))))

(deftest stdin-test
  (testing "- reads one color per line and always gives a list"
    (is (= "#ffffff\n#000080\n"
           (out {:stdin "#fff\n\n  navy  \n"} "convert" "-")))
    (is (= "[\"#ffffff\"]\n" (out {:stdin "#fff\n"} "convert" "-" "--json")))
    (is (= "[]\n" (out {:stdin ""} "convert" "-" "--json")))
    (is (= "" (out {:stdin ""} "convert" "-")))
    (is (= "" (out {:stdin ""} "lighten" "-" "0.2"))))
  (testing "stdin colors join the ones on the command line"
    (is (= "#000000\n#ffffff\n#ff0000\n"
           (out {:stdin "#fff\n"} "convert" "black" "-" "red"))))
  (testing "errors name the line"
    (let [{:keys [exit err]} (run {:stdin "#fff\n\nnope\n"} "convert" "-")]
      (is (= 2 exit))
      (is (str/starts-with?
           err "color-tools: stdin line 3: invalid color \"nope\"")))))

(deftest info-test
  (is (= ["input        #3498db"
          "hex          #3498db"
          "rgb          rgb(52, 152, 219)"
          "hsl          hsl(204.0719, 69.8745%, 53.1373%)"
          "hsv          hsv(204.0719, 76.2557%, 85.8824%)"
          "lab          lab(60.157 -6.096 -42.2295)"
          "oklab        oklab(0.6531 -0.0618 -0.1197)"
          "oklch        oklch(0.6531 0.1347 242.6867)"
          "alpha        1"
          "name         teal"
          "luminance    0.283"
          "brightness   130"
          "dark         false"
          "temperature  cool"
          "vibrant      true"
          "kelvin       none"
          "text-color   #000000"]
         (lines "info" "#3498db")))
  (testing "structured output keeps coordinates as numbers"
    (let [json (out "info" "rgba(255,255,255,0.5)" "--json")]
      (is (str/includes? json "\"rgb\": [255, 255, 255],"))
      (is (str/includes? json "\"alpha\": 0.5,"))
      (is (str/includes? json "\"kelvin\": 6503,"))
      (is (str/includes? json "\"text-color\": \"#000000\""))))
  (testing "several colors print as blocks"
    (is (= 35 (count (lines "info" "red" "blue"))))))

(deftest convert-test
  (are [input fmt expected] (= [expected] (lines "convert" input "--to" fmt))
    "#3498db" "hex" "#3498db"
    "#3498db" "rgb" "rgb(52, 152, 219)"
    "#3498db" "rgba" "rgba(52, 152, 219, 1)"
    "#3498db" "hsl" "hsl(204.0719, 69.8745%, 53.1373%)"
    "#3498db" "hsv" "hsv(204.0719, 76.2557%, 85.8824%)"
    "#3498db" "name" "teal"
    "white" "kelvin" "6503K"
    "red" "kelvin" "none"
    "hsl(204, 70%, 53%)" "hex" "#3398db"
    "hsv(204, 76%, 86%)" "hex" "#3599db"
    "oklch(0.6531 0.1347 242.6867)" "hex" "#3498db"
    "6500k" "hex" "#fffefa")
  (testing "translucent colors keep their alpha unless told otherwise"
    (is (= ["rgba(52, 152, 219, 0.5)"]
           (lines "convert" "rgba(52,152,219,0.5)")))
    (is (= ["#3498db"] (lines "convert" "rgba(52,152,219,0.5)" "-t" "hex")))
    (is (= ["#3498db80"] (lines "convert" "#3498db80" "--to" "hex8")))
    (is (= ["rgba(52, 152, 219, 0.502)"] (lines "convert" "#3498db80")))
    (is (= "\"#3498db80\"\n"
           (out "alpha" "#3498db" "0.5" "--to" "hex8" "--json"))))
  (testing "colors outside sRGB are clamped with a warning"
    (is (= {:exit 0
            :out "#00d600\n"
            :err (str "color-tools: warning: oklch(0.7 0.4 150) is outside"
                      " sRGB; clamped to #00d600\n")}
           (run "convert" "oklch(0.7 0.4 150)")))))

(deftest validate-test
  (is (= ["input   #FFF"
          "valid   true"
          "format  hex"
          "hex     #ffffff"
          "error   none"]
         (lines "validate" "#FFF")))
  (testing "invalid input exits 1 and says why"
    (let [{:keys [exit out err]} (run "validate" "rgb(300,0,0)")]
      (is (= [1 ""] [exit err]))
      (is (str/includes? out "valid   false"))
      (is (str/includes? out "error   rgb channels must be from 0 to 255"))))
  (testing "a channel too large for an integer is invalid, not wrapped"
    (doseq [input ["rgb(4294967296,0,0)" "4294967296,0,0"]]
      (let [{:keys [exit out err]} (run "validate" input)]
        (is (= [1 ""] [exit err]) input)
        (is (str/includes? out "valid   false") input))))
  (testing "one bad input fails the batch"
    (is (= 1 (:exit (run {:stdin "#fff\nnope\n"} "validate" "-"))))
    (is (= 0 (:exit (run {:stdin "#fff\nnavy\n"} "validate" "-")))))
  (testing "--as requires a format"
    (is (= 0 (:exit (run "validate" "#fff" "--as" "hex"))))
    (let [{:keys [exit out]} (run "validate" "navy" "--as" "hex")]
      (is (= 1 exit))
      (is (str/includes? out "error   expected hex, got name")))))

(deftest name-test
  (is (= "teal\n" (out "name" "#3498db")))
  (is (= "red\nnavy\n" (out "name" "#fe0000" "#000081")))
  (is (= ["black    #000000" "blue     #0000ff"] (take 2 (lines "names"))))
  (is (= 19 (count (lines "names"))))
  (is (str/includes? (out "names" "--to" "rgb" "--json")
                     "\"navy\": [0, 0, 128]")))

(deftest gamut-test
  (is (= ["input     #3498db"
          "in-gamut  true"
          "rgb       52 152 219"
          "clamped   #3498db"]
         (lines "gamut" "#3498db")))
  (let [{:keys [exit out err]} (run "gamut" "oklch(0.7 0.4 150)")]
    (is (= [1 ""] [exit err]))
    (is (= ["input     oklch(0.7 0.4 150)"
            "in-gamut  false"
            "rgb       -154.0082 213.8568 -83.3699"
            "clamped   #00d600"]
           (str/split-lines out)))))

(deftest adjust-test
  (testing "results match the library"
    (are [args expected] (= [expected] (apply lines args))
      ["lighten" "#3498db" "0.2"] (ct/lighten "#3498db" 0.2)
      ["darken" "#3498db" "20%"] (ct/darken "#3498db" 0.2)
      ["saturate" "#3498db" "0.2"] (ct/saturate "#3498db" 0.2)
      ["desaturate" "#3498db" "0.2"] (ct/desaturate "#3498db" 0.2)
      ["rotate" "#3498db" "-30"] (ct/adjust-hue "#3498db" -30)
      ["adjust-hue" "#3498db" "180"] (ct/adjust-hue "#3498db" 180)
      ["invert" "#3498db"] (ct/invert "#3498db")
      ["grayscale" "#3498db"] (ct/grayscale "#3498db")
      ["greyscale" "#3498db"] (ct/grayscale "#3498db")))
  (testing "known values"
    (is (= ["#8bc4ea"] (lines "lighten" "#3498db" "0.2")))
    (is (= ["#db7734"] (lines "rotate" "#3498db" "180")))
    (is (= ["#828282" "#4c4c4c"] (lines "grayscale" "#3498db" "red"))))
  (testing "alpha"
    (is (= ["rgba(52, 152, 219, 0.5)"] (lines "alpha" "#3498db" "0.5")))
    (is (= "[52, 152, 219, 0.5]\n"
           (out "alpha" "#3498db" "50%" "--to" "rgba" "--json")))
    (is (= ["#3498db"] (lines "alpha" "rgba(52,152,219,0.5)" "1"))))
  (testing "adjustments keep the alpha of the input"
    (is (= ["rgba(139, 196, 234, 0.5)"]
           (lines "lighten" "rgba(52,152,219,0.5)" "0.2")))
    (is (= ["rgba(203, 103, 36, 0.5)"]
           (lines "invert" "rgba(52,152,219,0.5)"))))
  (testing "a fixed argument of - runs the command once per line"
    (is (= "[\"#ff6666\", \"#6666ff\"]\n"
           (out {:stdin "#f00\n#00f\n"} "lighten" "-" "0.2" "--json"))))
  (testing "argument errors"
    (are [args message]
         (let [{:keys [exit err]} (apply run args)]
           (and (= 2 exit)
                (str/starts-with? err (str "color-tools: " message))))
      ["lighten" "#fff"] "missing AMOUNT\nUsage: color-tools lighten COLOR"
      ["lighten" "#fff" "2"] "AMOUNT must be from 0 to 1, or 0% to 100%"
      ["lighten" "#fff" "0.1" "0.2"] "unexpected argument \"0.2\""
      ["rotate" "#fff" "far"] "DEGREES must be a number, got \"far\""
      ["alpha" "#fff" "1.5"] "ALPHA must be from 0 to 1")))

(deftest mix-test
  (testing "mix"
    (is (= ["#800080"] (lines "mix" "#ff0000" "#0000ff")))
    (is (= ["#bf0040"] (lines "mix" "#ff0000" "#0000ff" "--ratio" "0.25")))
    (is (= ["#ff0000"] (lines "mix" "#ff0000" "#0000ff" "-r" "0%"))))
  (testing "blend modes match the library"
    (are [mode expected]
         (= [expected] (lines "blend" "#ff8040" "#4080ff" "--mode" mode))
      "multiply" (ct/blend-multiply "#ff8040" "#4080ff")
      "screen" (ct/blend-screen "#ff8040" "#4080ff")
      "overlay" (ct/blend-overlay "#ff8040" "#4080ff"))
    (is (= (lines "blend" "#ff8040" "#4080ff" "--mode" "multiply")
           (lines "blend" "#ff8040" "#4080ff"))
        "multiply is the default"))
  (testing "alpha compositing keeps the resulting alpha"
    (is (= ["#ff8080"]
           (lines "blend" "#ffffff" "rgba(255,0,0,0.5)" "-m" "alpha")))
    (is (= ["rgba(170, 0, 85, 0.75)"]
           (lines "blend" "rgba(0,0,255,0.5)" "rgba(255,0,0,0.5)" "-m"
                  "alpha"))))
  (testing "unknown mode"
    (let [{:keys [exit err]} (run "blend" "#fff" "#000" "--mode" "nope")]
      (is (= 2 exit))
      (is (str/includes? err "--mode must be one of multiply, screen"))))
  (testing "tint, shade and tone"
    (is (= ["#9acced"] (lines "tint" "#3498db" "0.5")))
    (is (= ["#1a4c6e"] (lines "shade" "#3498db" "0.5")))
    (is (= ["#5a8cae"] (lines "tone" "#3498db" "50%"))))
  (testing "series"
    (is (= (ct/tints "#3498db") (lines "tints" "#3498db")))
    (is (= (ct/shades "#3498db" 3) (lines "shades" "#3498db" "-n" "3")))
    (is (= "[\"#5a8cae\", \"#808080\"]\n"
           (out "tones" "#3498db" "--count" "2" "--json")))
    (is (= ["#ff8080 #ffffff" "#8080ff #ffffff"]
           (lines {:stdin "#f00\n#00f\n"} "tints" "-" "-n" "2")))
    (is (= 2 (:exit (run "tints" "#fff" "--count" "0"))))))

(deftest palette-test
  (testing "each type matches the library"
    (are [type expected]
         (= expected (lines "palette" "#3498db" "--type" type))
      "complementary" [(ct/complementary "#3498db")]
      "triadic" (ct/triadic "#3498db")
      "tetradic" (ct/tetradic "#3498db")
      "analogous" (ct/analogous "#3498db")
      "split-complementary" (ct/split-complementary "#3498db")
      "monochromatic" (ct/monochromatic "#3498db")))
  (testing "--count and --angle"
    (is (= (ct/analogous "#3498db" 5 15)
           (lines "palette" "#3498db" "--type" "analogous" "--count" "5"
                  "--angle" "15")))
    (is (= (ct/split-complementary "#3498db" 45)
           (lines "palette" "#3498db" "--type" "split-complementary"
                  "--angle" "45")))
    (is (= (ct/monochromatic "#3498db" 3)
           (lines "palette" "#3498db" "--type" "monochromatic" "-n" "3"))))
  (testing "without --type, every harmony"
    (is (= ["complementary        #db7734"
            "triadic              #db3498 #98db34"
            "tetradic             #cb34db #db7734 #45db34"
            "analogous            #3445db #7734db #cb34db"
            "split-complementary  #db3445 #dbcb34"
            "monochromatic        #0f3a57 #1f6594 #328fcd #73b0d8 #b1d1e7"]
           (lines "palette" "#3498db")))
    (is (str/includes? (out "palette" "#3498db" "--json")
                       "\"triadic\": [\"#db3498\", \"#98db34\"],")))
  (testing "random needs no color"
    (let [colors (lines "palette" "--type" "random" "--count" "8")]
      (is (= 8 (count colors)))
      (is (every? ct/valid-hex? colors))))
  (testing "errors"
    (are [args message]
         (let [{:keys [exit err]} (apply run args)]
           (and (= 2 exit)
                (str/starts-with? err (str "color-tools: " message))))
      ["palette"] "missing COLOR\nOnly --type random works without a color."
      ["palette" "#fff" "--type" "nope"] "--type must be one of complementary"
      ["palette" "#fff" "--type" "monochromatic" "-n" "0"]
      "--count must be a whole number of at least 1")))

(deftest random-test
  (is (ct/valid-hex? (str/trim (out "random"))))
  (is (= 5 (count (lines "random" "--count" "5"))))
  (is (ct/valid-hsl?
       (reader/read-string (out "random" "--to" "hsl" "--json")))))

(deftest gradient-test
  (is (= (ct/gradient ["#ff0000" "#0000ff"] 5)
         (lines "gradient" "#ff0000" "#0000ff")))
  (is (= ["#ff0000" "#ff0080" "#ff00ff" "#8000ff" "#0000ff"]
         (lines "gradient" "#ff0000" "#0000ff" "--steps" "5" "--space"
                "hsl")))
  (is (= (ct/gradient ["#ff0000" "#0000ff"] 4 :hsv)
         (lines "gradient" "#ff0000" "#0000ff" "--steps" "4" "--space"
                "hsv")))
  (testing "more than two stops, from the command line or stdin"
    (is (= "[\"#ff0000\", \"#ffff00\", \"#008000\"]\n"
           (out "gradient" "red" "yellow" "green" "--steps" "3" "--json")))
    (is (= ["#ff0000" "#ffff00" "#008000"]
           (lines {:stdin "red\nyellow\ngreen\n"} "gradient" "-" "--steps"
                  "3"))))
  (testing "errors"
    (are [args message]
         (let [{:keys [exit err]} (apply run args)]
           (and (= 2 exit)
                (str/starts-with? err (str "color-tools: " message))))
      ["gradient" "red"]
      (str "expected at least 2 COLOR arguments\n"
           "Usage: color-tools gradient COLOR COLOR...")
      ["gradient" "red" "blue" "--steps" "0"]
      "--steps must be a whole number of at least 1"
      ["gradient" "red" "blue" "--space" "lab"]
      "--space must be one of rgb, hsl, hsv")))

(deftest interpolate-test
  (is (= ["#800080"] (lines "interpolate" "#ff0000" "#0000ff")))
  (is (= ["#bf0040"] (lines "interpolate" "#ff0000" "#0000ff" "--at" "0.25")))
  (is (= ["#ff0000"] (lines "interpolate" "#ff0000" "#0000ff" "--at" "0")))
  (is (= ["#0000ff"] (lines "interpolate" "#ff0000" "#0000ff" "--at" "100%")))
  (testing "several positions give a list"
    (is (= ["#ff3300" "#ffff00" "#008000"]
           (lines "interpolate" "red" "yellow" "green" "--at" "0.1,0.5"
                  "--at" "1" "--space" "hsl"))))
  (is (= 2 (:exit (run "interpolate" "red" "blue" "--at" "2")))))

(deftest kelvin-test
  (is (= [(ct/kelvin->hex 6500)] (lines "kelvin" "6500")))
  (is (= ["rgb(255, 167, 87)" "rgb(255, 206, 166)"]
         (lines "kelvin" "2700" "4000k" "--to" "rgb")))
  (let [{:keys [exit err]} (run "kelvin" "500")]
    (is (= 2 exit))
    (is (str/includes? err "KELVIN must be from 1000 to 40000 kelvin"))))

(defn- fails-with?
  "True when the CLI exits with `code` and stderr starts with `message`.
   A map as the first argument is the process, as for `run`."
  [& args]
  (let [[process [code message & args]] (if (map? (first args))
                                          [(first args) (rest args)]
                                          [{} args])
        {:keys [exit err]} (apply run process args)]
    (and (= code exit)
         (str/starts-with? err (str "color-tools: " message)))))

(deftest contrast-test
  (is (= ["ratio     3.15"
          "aa        false"
          "aa-large  true"
          "aaa       false"]
         (lines "contrast" "#3498db" "#ffffff")))
  (testing "without --level a low ratio is not a failure"
    (is (= 0 (:exit (run "contrast" "#777" "#888")))))
  (testing "--level turns it into a check"
    (are [level exit] (= exit (:exit (run "contrast" "#3498db" "#ffffff"
                                          "--level" level)))
      "aa-large" 0
      "aa" 1
      "aaa" 1)
    (is (= (str "{\n"
                "  \"ratio\": 21,\n"
                "  \"aa\": true,\n"
                "  \"aa-large\": true,\n"
                "  \"aaa\": true,\n"
                "  \"level\": \"aaa\",\n"
                "  \"pass\": true\n"
                "}\n")
           (out "contrast" "#000" "#fff" "-l" "aaa" "--json"))))
  (testing "the check uses the unrounded ratio, like the library"
    (is (= 1 (:exit (run "contrast" "#006ffb" "#ffffff" "--level" "aa")))))
  (testing "translucent text is composited onto the background"
    (is (= (lines "contrast" "rgb(127.5,127.5,127.5)" "#ffffff")
           (lines "contrast" "rgba(0,0,0,0.5)" "#ffffff"))))
  (testing "a whole palette from stdin; one failure fails the run"
    (let [{:keys [exit out]} (run {:stdin "#000\n#3498db\n"}
                                  "contrast" "-" "#fff" "--level" "aa"
                                  "--edn")]
      (is (= 1 exit))
      (is (= (str "[{:ratio " #?(:clj "21.0" :cljs "21") "\n"
                  "  :aa true\n"
                  "  :aa-large true\n"
                  "  :aaa true\n"
                  "  :level :aa\n"
                  "  :pass true}\n"
                  " {:ratio 3.15\n"
                  "  :aa false\n"
                  "  :aa-large true\n"
                  "  :aaa false\n"
                  "  :level :aa\n"
                  "  :pass false}]\n")
             out))))
  (is (fails-with? 2 "--level must be one of aa, aa-large, aaa"
                   "contrast" "#000" "#fff" "--level" "a")))

(deftest accessibility-test
  (testing "luminance"
    (is (= ["0.283"] (lines "luminance" "#3498db")))
    (is (= (str (ct/luminance "#3498db") "\n")
           (out "luminance" "#3498db" "--json"))))
  (testing "text-color"
    (is (= ["#000000" "#000000"] (lines "text-color" "#3498db" "#fff")))
    (is (= ["#000000"] (lines "contrast-text" "#3498db"))))
  (testing "accessible"
    (is (= ["#207ab6"]
           (lines "accessible" "#3498db" "--on" "#ffffff")))
    (is (= ["#3498db"]
           (lines "accessible" "#3498db" "--on" "#000000")))
    (is (= [(ct/find-accessible-color "#ffffff" "#3498db")]
           (lines "accessible" "#3498db" "--on" "#ffffff")))
    (is (= [(ct/find-accessible-color "#000000" "#3498db" :aaa)]
           (lines "accessible" "#3498db" "--on" "#000" "--level" "aaa")))
    (is (= {:exit 1
            :out "none\n"
            :err (str "color-tools: warning: no lightness of #3498db"
                      " reaches aaa on #777777\n")}
           (run "accessible" "#3498db" "--on" "#777" "--level" "aaa")))
    (is (fails-with? 2 "--on BACKGROUND is required" "accessible" "#fff"))
    (is (fails-with? 2 "invalid color \"nope\""
                     "accessible" "#fff" "--on" "nope"))))

(deftest most-readable-test
  (is (= ["#000000"] (lines "most-readable" "#555" "#000" "--on" "#fff")))
  (is (= ["#555555"] (lines "most-readable" "#555" "#000" "--on" "#fff"
                            "--prefer" "first")))
  (is (= 1 (:exit (run "most-readable" "#175a31" "--on" "#84cf96"
                       "--level" "aa"))))
  (is (= 2 (:exit (run "most-readable" "#0008" "--on" "#fff")))))

(deftest text-color-level-test
  (testing "text-color, its alias and info honor each requested level"
    (doseq [[background level expected]
            [["#3498db" "aa" "#000000"]
             ["#3498db" "aa-large" "#ffffff"]
             ["#3498db" "aaa" "#000000"]
             ["#b8461f" "aaa" "#ffffff"]
             ["#767676" "aa" "#ffffff"]]]
      (doseq [command ["text-color" "contrast-text"]]
        (is (= [expected] (lines command background "--level" level))
            (pr-str command background level)))
      (is (= (str "text-color   " expected)
             (last (lines "info" background "--level" level)))
          (pr-str background level))))
  (testing "stdin and structured output use the requested level"
    (is (= "[\"#ffffff\", \"#000000\"]\n"
           (out {:stdin "#3498db\n#fff\n"} "text-color" "-" "-l"
                "aa-large" "--json"))))
  (testing "AA is the default, including the color shorthand"
    (is (= (out "text-color" "#3498db")
           (out "text-color" "#3498db" "--level" "aa")))
    (is (= (out "info" "#3498db" "--level" "aa-large")
           (out "#3498db" "--level" "aa-large"))))
  (is (fails-with? 2 "--level must be one of aa, aa-large, aaa"
                   "text-color" "#3498db" "--level" "invalid")))

(deftest theme-test
  (let [theme (ct/accessible-theme "#3498db")]
    (testing "tokens in a stable order"
      (is (= ["mode           light"
              "level          aa"
              "background     #f7fbfe"
              "on-background  #111827"
              "surface        #ebf5fb"
              "on-surface     #111827"
              "muted          #b2bbc3"
              "on-muted       #374151"
              "primary        #3498db"
              "on-primary     #000000"
              "secondary      #3437db"
              "on-secondary   #ffffff"
              "accent         #db7734"
              "on-accent      #000000"
              "border         #d9dde0"
              "focus-ring     #8534db"
              "scale"
              "  50   #f5fafd"
              "  100  #ebf5fb"
              "  200  #cce5f6"
              "  300  #aed6f1"
              "  400  #7bbce8"
              "  500  #3498db"
              "  600  #2c81ba"
              "  700  #246a99"
              "  800  #1d5478"
              "  900  #153d58"]
             (lines "theme" "#3498db"))))
    (testing "every token of the library theme is printed"
      (let [printed (out "theme" "#3498db" "--edn")]
        (doseq [[k v] (dissoc theme :scale :mode :level)]
          (is (str/includes? printed (str k " " (pr-str v)))))
        (doseq [[k v] (:scale theme)]
          (is (str/includes? printed (str k " " (pr-str v)))))))
    (testing "CSS output holds every custom property, in order"
      (let [css (lines "theme" "#3498db" "--format" "css")
            vars (ct/theme->css-vars theme)]
        (is (= ":root {" (first css)))
        (is (= "}" (last css)))
        (is (= "  --ct-background: #f7fbfe;" (second css)))
        (is (= "  --ct-scale-900: #153d58;" (last (butlast css))))
        (is (= (set (map (fn [[k v]] (str "  " k ": " v ";")) vars))
               (set (rest (butlast css))))))))
  (testing "modes and levels"
    (is (= (:on-primary (ct/accessible-theme "#3498db"
                                             {:mode :dark :level :aaa}))
           (second (re-find #"on-primary\s+(\S+)"
                            (:out (run "theme" "#3498db" "--mode" "dark"
                                       "--level" "aaa"))))))
    (is (str/includes? (out "theme" "#3498db" "-m" "dark" "--json")
                       "\"mode\": \"dark\""))
    (is (fails-with? 2 "--mode must be one of light, dark, both"
                     "theme" "#fff" "--mode" "sepia")))
  (testing "--mode both gives the light and the dark theme"
    (let [light (lines "theme" "#3498db" "--format" "css")
          dark (lines "theme" "#3498db" "--mode" "dark" "--format" "css")
          indented (map #(str "  " %) dark)]
      (testing "as CSS, dark goes in a media query"
        (is (= (concat light
                       ["" "@media (prefers-color-scheme: dark) {"]
                       indented
                       ["}"])
               (lines "theme" "#3498db" "--mode" "both" "--format" "css"))))
      (testing "or under --dark-selector"
        (is (= (concat light [""] (cons ".dark {" (rest dark)))
               (lines "theme" "#3498db" "--mode" "both" "--format" "css"
                      "--dark-selector" ".dark")))))
    (testing "as data, a map of the two themes"
      (let [json (out "theme" "#3498db" "--mode" "both" "--json")]
        (is (str/includes? json "\"light\": {\n    \"mode\": \"light\","))
        (is (str/includes? json "\"dark\": {\n    \"mode\": \"dark\",")))
      (is (= ["light" "  mode           light"]
             (take 2 (lines "theme" "#3498db" "--mode" "both"))))
      (is (str/includes? (out "theme" "#3498db" "--mode" "both" "--vars"
                              "--edn")
                         ":dark {\"--ct-background\" \"#06121a\"")))
    (is (fails-with? 2 "--dark-selector needs --mode both"
                     "theme" "#fff" "--dark-selector" ".dark")))
  (testing "a text token that misses the level gets a warning"
    (is (= {:exit 0
            :out ""
            :err (str "color-tools: warning: on-primary has 6.66:1 on"
                      " primary #3498db; no text color reaches aaa (7:1) on"
                      " it\n"
                      "color-tools: warning: on-accent has 6.7:1 on accent"
                      " #db7734; no text color reaches aaa (7:1) on it\n")}
           (run "theme" "#3498db" "--level" "aaa" "--quiet")))
    (testing "once, not once per mode"
      (is (= (:err (run "theme" "#3498db" "--level" "aaa"))
             (:err (run "theme" "#3498db" "--level" "aaa" "--mode"
                        "both")))))
    (testing "none when every pair meets the level"
      (is (= "" (:err (run "theme" "#3498db"))))
      (is (= "" (:err (run "theme" "#ffff00" "--mode" "dark" "--level"
                           "aaa"))))))
  (testing "CSS for a color read from stdin"
    (is (= (out "theme" "#3498db" "--format" "css")
           (out {:stdin "#3498db\n"} "theme" "-" "--format" "css")))
    (is (= (out "theme" "#3498db" "--mode" "both" "--format" "css")
           (out {:stdin "#3498db\n"} "theme" "-" "--mode" "both" "--format"
                "css")))
    (is (fails-with? {:stdin "#3498db\n#e74c3c\n"} 2
                     "--format css takes one color; got 2"
                     "theme" "-" "--format" "css")))
  (testing "--prefix and --selector"
    (let [css (lines "theme" "#3498db" "--format" "css" "--prefix" "brand"
                     "--selector" "[data-theme=dark]")]
      (is (= "[data-theme=dark] {" (first css)))
      (is (= "  --brand-background: #f7fbfe;" (second css))))
    (is (= "  --x_background: #f7fbfe;"
           (second (lines "theme" "#3498db" "--format" "css"
                          "--prefix=--x_"))))
    (is (fails-with? 2 "--prefix may contain only letters, digits, - and _"
                     "theme" "#fff" "--prefix" "a b")))
  (testing "--vars gives the custom properties as data"
    (is (= "--ct-background     #f7fbfe"
           (first (lines "theme" "#3498db" "--vars"))))
    (is (str/includes? (out "theme" "#3498db" "--vars" "--json")
                       "\"--ct-scale-900\": \"#153d58\"")))
  (testing "--to converts CSS values, when the format is a CSS color"
    (is (= "  --ct-primary: oklch(0.653 0.135 242.687);"
           (some #(when (str/includes? % "--ct-primary:") %)
                 (lines "theme" "#3498db" "--format" "css" "--to" "oklch"
                        "-p" "3"))))
    (is (fails-with? 2 "--to hsv is not a CSS color"
                     "theme" "#fff" "--format" "css" "--to" "hsv"))))

(deftest compare-test
  (testing "distance"
    (is (= ["43.0465"] (lines "distance" "#3498db" "#2980b9")))
    (is (= (str (ct/color-distance "#3498db" "#2980b9") "\n")
           (out "distance" "#3498db" "#2980b9" "--json")))
    (is (= (str (ct/delta-e "#3498db" "#2980b9") "\n")
           (out "distance" "#3498db" "#2980b9" "--metric" "delta-e"
                "--json")))
    (is (= (str (ct/delta-e-2000 "#3498db" "#2980b9") "\n")
           (out "distance" "#3498db" "#2980b9" "--metric" "ciede2000"
                "--json")))
    (is (= (str (ct/delta-e-2000 "#3498db" "#2980b9") "\n")
           (out "distance" "#3498db" "#2980b9" "--metric" "ciede2000"
                "--edn")))
    (is (= (str (ct/delta-e-ok "#3498db" "#2980b9") "\n")
           (out "distance" "#3498db" "#2980b9" "--metric" "oklab"
                "--json")))
    (is (= (str (ct/delta-e-ok "#3498db" "#2980b9") "\n")
           (out "distance" "#3498db" "#2980b9" "--metric" "oklab"
                "--edn"))))
  (testing "similar"
    (is (= ["metric     rgb"
            "distance   1.4142"
            "threshold  50"
            "similar    true"]
           (lines "similar" "#3498db" "#3499dc")))
    (are [args exit] (= exit (:exit (apply run "similar" args)))
      ["#3498db" "#2980b9"] 0
      ["#3498db" "#2980b9" "--threshold" "40"] 1
      ["#3498db" "#3499dc" "--metric" "delta-e"] 0
      ["#3498db" "#2980b9" "--metric" "delta-e"] 1
      ["#3498db" "#2980b9" "--metric" "delta-e" "--threshold" "11"] 0
      ["#3498db" "#3499dc" "--metric" "ciede2000"] 0
      ["#3498db" "#2980b9" "--metric" "ciede2000"] 1
      ["#3498db" "#2980b9" "--metric" "ciede2000" "--threshold" "10"] 0
      ["#3498db" "#3499dc" "--metric" "oklab"] 0
      ["#3498db" "#2980b9" "--metric" "oklab"] 1
      ["#3498db" "#2980b9" "--metric" "oklab" "--threshold" "0.2"] 0)
    (is (str/includes?
         (out "similar" "#3498db" "#3499dc" "--metric" "ciede2000" "--json")
         "\"metric\": \"ciede2000\""))
    (is (str/includes?
         (out "similar" "#3498db" "#3499dc" "--metric" "oklab" "--edn")
         ":metric :oklab")))
  (testing "simulate"
    (let [expected (ct/simulate-cvd "#e74c3c" :deuteranopia 1.0)
          expected2 (ct/simulate-cvd "#2ecc71" :deuteranopia 1.0)]
      (is (= [expected] (lines "simulate" "deuteranopia" "#e74c3c")))
      (is (= (str "\"" expected "\"\n")
             (out "simulate" "deuteranopia" "#e74c3c" "--json")))
      (is (= (str "\"" expected "\"\n")
             (out "simulate" "deuteranopia" "#e74c3c" "--edn")))
      (is (= (str "[\"" expected "\", \"" expected2 "\"]\n")
             (out "simulate" "deuteranopia" "#e74c3c" "#2ecc71" "--json")))
      (is (= (str "[\"" expected "\" \"" expected2 "\"]\n")
             (out "simulate" "deuteranopia" "#e74c3c" "#2ecc71" "--edn"))))
    (is (= ["#e74c3c"]
           (lines "simulate" "protanopia" "#e74c3c" "--severity" "0")))
    (is (= [(ct/simulate-cvd "#3498db" :tritanopia 0.5)]
           (lines "simulate" "tritanopia" "#3498db" "--severity" "0.5")))
    (is (= [(ct/simulate-cvd "#e74c3c" :achromatopsia 1.0)]
           (lines "simulate" "achromatopsia" "#e74c3c")))
    (is (fails-with? 2 "DEFICIENCY must be one of protanopia, deuteranopia"
                     "simulate" "unknown" "#e74c3c"))
    (is (fails-with? 2 "--severity must be from 0 to 1"
                     "simulate" "protanopia" "#e74c3c" "--severity" "2")))
  (testing "is"
    (are [args exit expected]
         (= {:exit exit :out expected :err ""} (apply run "is" args))
      ["dark" "#2c3e50"] 0 "true\n"
      ["light" "#2c3e50"] 1 "false\n"
      ["warm" "red"] 0 "true\n"
      ["cool" "red"] 1 "false\n"
      ["vibrant" "#3498db"] 0 "true\n"
      ["vibrant" "#3498db" "--threshold" "80"] 1 "false\n"
      ["muted" "#3498db" "--threshold" "80"] 0 "true\n"
      ["vibrant" "red" "--threshold" "99.5"] 0 "true\n"
      ["vibrant" "red" "--threshold" "100"] 1 "false\n"
      ["muted" "red" "--threshold" "100"] 0 "true\n"
      ["muted" "black" "--threshold" "0"] 0 "true\n"
      ["warm" "red" "blue" "--json"] 1 "[true, false]\n"
      ["dark" "#000" "--quiet"] 0 "")
    (is (fails-with? 2 "PROPERTY must be one of warm, cool, light, dark"
                     "is" "shiny" "red"))
    (is (fails-with? 2 "--threshold applies only to vibrant and muted"
                     "is" "dark" "red" "--threshold" "3")))
  (testing "brightness and temperature"
    (is (= ["130"] (lines "brightness" "#3498db")))
    (is (= ["cool" "warm"] (lines "temperature" "#3498db" "red")))
    (is (= "[\"cool\", \"warm\"]\n"
           (out "temperature" "#3498db" "red" "--json")))
    (is (= "[:cool :warm]\n" (out "temperature" "#3498db" "red" "--edn")))))

(deftest every-command-has-help-test
  (doseq [command (mapcat #(cons (:name %) (:aliases %)) commands/commands)
          :let [help (out "help" command)]]
    (testing command
      (is (str/starts-with? help "Usage: color-tools "))
      (is (str/includes? help "Examples:"))
      (doseq [line (str/split-lines help)]
        (is (<= (count line) 80) line)))))

(deftest completions-test
  (testing "each shell gets a script that knows every command and option"
    (doseq [shell ["bash" "zsh" "fish"]
            :let [script (out "completions" shell)]]
      (testing shell
        (doseq [command (map :name commands/commands)]
          (is (str/includes? script command)))
        (doseq [word ["help" "completions" "to" "dark-selector" "oklch"
                      "split-complementary" "aa-large" "delta-e" "ciede2000"
                      "oklab" "protanopia" "simulate" "vibrant"]]
          (is (str/includes? script word) word)))))
  (testing "fish completes global options before a command"
    (is (str/includes?
         (out "completions" "fish")
         (str "-n 'not __color_tools_command >/dev/null; or contains -- "
              "(__color_tools_command) help' -l to -s t"))))
  (testing "help completes completions as a topic"
    (is (re-find #"\(__color_tools_command\) help' -a '[^']* completions'"
                 (out "completions" "fish"))))
  (testing "the scripts say which shell they are for"
    (is (str/starts-with? (out "completions" "bash") "# bash completion"))
    (is (str/starts-with? (out "completions" "zsh") "#compdef color-tools"))
    (is (str/starts-with? (out "completions" "fish") "# fish completion")))
  (testing "errors"
    (is (fails-with? 2 "missing SHELL\nUsage: color-tools completions"
                     "completions"))
    (is (fails-with? 2 "SHELL must be one of bash, zsh, fish"
                     "completions" "powershell"))
    (is (fails-with? 2 "unexpected argument \"zsh\""
                     "completions" "bash" "zsh"))))

(deftest full-precision-integration-test
  (let [json (fn [& args]
               (reader/read-string (apply out (concat args ["--json"]))))]
    (testing "fractional RGB and alpha survive parsing and alpha changes"
      (is (= [0.25 1.5 2.75 0.1234567]
             (json "convert" "rgba(0.25,1.5,2.75,0.1234567)"
                   "--to" "rgba")))
      (is (= [0.25 1.5 2.75 0.7]
             (json "alpha" "rgb(0.25,1.5,2.75)" "0.7" "--to" "rgba"))))
    (testing "HSL and HSV conversions opt into full precision"
      (doseq [color ["hsl(0,0%,50%)" "hsv(0,0%,50%)"]]
        (is (= [127.5 127.5 127.5] (json "convert" color "--to" "rgb"))))
      (doseq [format ["hsl" "hsv"]]
        (is (= [0 0 50]
               (json "convert" "rgb(127.5,127.5,127.5)" "--to" format))))
      (let [[h s l] (json "convert" "#3498db" "--to" "hsl")]
        (is (< (Math/abs (- h 204.0718562874251)) 1.0E-10))
        (is (< (Math/abs (- s 69.8744769874477)) 1.0E-10))
        (is (< (Math/abs (- l 53.13725490196078)) 1.0E-10))))
    (testing "Oklab round trips retain fractional sRGB coordinates"
      (let [lab (json "convert" "rgb(10.7,20.2,30.9)" "--to" "oklab")
            input (str "oklab(" (str/join " " lab) ")")
            rgb (json "convert" input "--to" "rgb")]
        (is (every? #(< (Math/abs %) 1.0E-7)
                    (map - rgb [10.7 20.2 30.9])))))
    (testing "mixing, compositing and interpolation retain fractions"
      (is (= [0.625 1.25 1.875]
             (json "mix" "rgb(0.25,1.5,2.75)" "rgb(1,1,1)"
                   "--to" "rgb")))
      (is (= [[127.5 127.5 127.5] [255 255 255]]
             (json "tints" "black" "--count" "2" "--to" "rgb")))
      (is (= [127.5 127.5 127.5 1]
             (json "blend" "black" "rgba(255,255,255,0.5)"
                   "--mode" "alpha" "--to" "rgba")))
      (is (= [127.5 127.5 127.5]
             (json "interpolate" "black" "white" "--to" "rgb")))
      (is (= [[0 0 0] [127.5 127.5 127.5] [255 255 255]]
             (json "gradient" "black" "white" "--steps" "3"
                   "--to" "rgb"))))
    (testing "CSS rounding keeps alpha precision and RGB in range"
      (is (= [13 1 255 0.123]
             (json "convert" "rgba(12.6,0.6,254.8,0.1234567)"
                   "--to" "rgba" "--precision" "0")))
      (is (= "rgba(255, 0, 100, 0.5)\n"
             (out "convert" "rgba(255,0,96,0.5)" "--to" "rgba"
                  "--significant" "1"))))
    (testing "fractional luminance uses the current WCAG transfer cutoff"
      (is (< (Math/abs (- (json "luminance" "rgb(10.1,10.1,10.1)")
                          (/ 10.1 255 12.92)))
             1.0E-15)))
    (testing "Lab white is neutral and zero hue adjustments are identities"
      (is (= [100 0 0] (json "convert" "white" "--to" "lab")))
      (is (= "#123456\n" (out "rotate" "#123456" "0"))))
    (testing "one-step gradients and neutral monochromatic palettes"
      (is (= ["#ff0000"]
             (json "gradient" "red" "blue" "--steps" "1")))
      (is (= ["#333333"]
             (json "palette" "#808080" "--type" "monochromatic"
                   "--count" "1")))
      (is (= ["#333333" "#808080" "#cccccc"]
             (json "palette" "#808080" "--type" "monochromatic"
                   "--count" "3"))))))

(deftest overflowing-coordinates-test
  (doseq [color ["oklab(1e200 0 0)" "oklch(1e200 0 0)"]]
    (let [{:keys [exit out err]} (run "validate" color "--json")]
      (is (= [1 ""] [exit err]))
      (is (str/includes? out "\"valid\": false"))
      (is (str/includes? out "coordinates are too large to convert")))
    (let [{:keys [exit err]} (run "convert" color)]
      (is (= 2 exit))
      (is (str/starts-with? err "color-tools: invalid color"))
      (is (not (str/includes? err "Assert failed")))))
  (testing "one overflowing color does not abort a validation batch"
    (let [{:keys [exit out err]}
          (run {:stdin "red\noklab(1e200 0 0)\nblue\n"}
               "validate" "-" "--edn")]
      (is (= [1 ""] [exit err]))
      (is (= 3 (count (reader/read-string out)))))))

(deftest native-colorspace-conversions-test
  (testing "out-of-sRGB coordinates survive native-space conversions"
    (doseq [[input expected]
            [["oklab(0.7 0.4 0.4)" [0.7 0.4 0.4]]
             ["oklch(0.7 0.4 150 / 0.25)"
              (ct/oklch->oklab [0.7 0.4 150])]]]
      (let [actual (reader/read-string
                    (out "convert" input "--to" "oklab" "--json"))]
        (is (every? #(< (Math/abs %) 1.0E-12) (map - expected actual))))
      (let [actual (reader/read-string
                    (out "convert" input "--to" "oklch" "--json"))
            expected (ct/oklab->oklch expected)]
        (is (every? #(< (Math/abs %) 1.0E-12) (map - expected actual))))))
  (testing "sRGB output still warns when native coordinates are clipped"
    (let [{:keys [out err]} (run "convert" "oklab(0.7 0.4 0.4)")]
      (is (= "#ff0000\n" out))
      (is (str/includes? err "outside sRGB; clamped to #ff0000")))))

(deftest configuration-before-stdin-test
  (doseq [[args message]
          [[["theme" "-" "--mode" "sepia"] "--mode must be one of"]
           [["blend" "-" "red" "--mode" "sepia"] "--mode must be one of"]
           [["accessible" "-"] "--on BACKGROUND is required"]
           [["is" "dark" "-" "--threshold" "3"]
            "--threshold applies only to vibrant and muted"]
           [["is" "vibrant" "-" "--threshold" "100.1"]
            "--threshold must be from 0 to 100"]
           [["is" "muted" "-" "--threshold" "101"]
            "--threshold must be from 0 to 100"]
           [["theme" "-" "--prefix" "bad prefix"]
            "--prefix may contain only"]
           [["theme" "-" "--dark-selector" ".dark"]
            "--dark-selector needs --mode both"]
           [["convert" "-" "--format" "css"]
            "--format css is not available for 'convert'"]
           [["theme" "-" "--format" "css" "--to" "lab"]
            "--to lab is not a CSS color"]]]
    (doseq [stdin ["" "red\n"]]
      (let [{:keys [exit out err]} (apply run {:stdin stdin} args)]
        (is (= [2 ""] [exit out]) (pr-str args))
        (is (str/includes? err message) err)))
    (doseq [quiet [[] ["--quiet"]]]
      (let [result (cli/run!
                    (into args quiet)
                    {:stdin #(throw (ex-info "stdin was read" {}))})]
        (is (= [2 ""] ((juxt :exit :out) result)) (pr-str result))
        (is (str/includes? (:err result) message) (pr-str result))))))

(deftest option-color-warning-test
  (doseq [quiet [[] ["--quiet"]]]
    (let [{:keys [exit err]}
          (apply run (concat ["accessible" "red" "--on"
                              "oklch(0.7 0.4 150)"] quiet))]
      (is (= 0 exit))
      (is (= (str "color-tools: warning: oklch(0.7 0.4 150) is outside"
                  " sRGB; clamped to #00d600\n")
             err)))))

(deftest interpolation-output-parity-test
  (doseq [colors [["#001801" "#003002"]
                  ["#72c1d8" "#13ab9d"]
                  ["#9988ee" "#3498db"]]
          space [:rgb :hsl :hsv]]
    (let [actual (reader/read-string
                  (apply out (concat ["gradient"] colors
                                     ["--steps" "7" "--space" (name space)
                                      "--json"])))]
      (is (= (vec (ct/gradient colors 7 space)) actual)
          (pr-str [colors space])))
    (doseq [position [0.5 (/ 2.0 3)]]
      (let [actual (reader/read-string
                    (apply out (concat ["interpolate"] colors
                                       ["--at" (str position)
                                        "--space" (name space) "--json"])))]
        (is (= (ct/interpolate colors position space) actual)
            (pr-str [colors position space])))))
  (testing "a single stop retains alpha without quantizing coordinates"
    (is (= [[0.25 1.5 2.75 0.5]]
           (reader/read-string
            (out "gradient" "rgba(0.25,1.5,2.75,0.5)" "white"
                 "--steps" "1" "--to" "rgba" "--json"))))))

(deftest control-byte-sanitization-test
  (let [ansi-payload "\u001b[31mMARKER\u001b[0m"
        c1-payload "\u009b31mMARKER"]
    (testing "validate - --no-color escapes ANSI and C1 control bytes"
      (let [{:keys [exit out err]}
            (run {:stdin (str ansi-payload "\n" c1-payload "\n")}
                 "validate" "-" "--no-color")]
        (is (= [1 ""] [exit err]))
        (is (not (str/includes? out "\u001b")))
        (is (not (str/includes? out "\u009b")))
        (is (str/includes? out "\\u001b[31mMARKER\\u001b[0m"))
        (is (str/includes? out "\\u009b31mMARKER"))))
    (testing "validate - --edn escapes control bytes and remains valid EDN"
      (let [{:keys [exit out err]}
            (run {:stdin (str ansi-payload "\n")}
                 "validate" "-" "--edn")]
        (is (= [1 ""] [exit err]))
        (is (not (str/includes? out "\u001b")))
        (let [parsed (reader/read-string out)]
          (is (= ansi-payload (:input (first parsed))))
          (is (false? (:valid (first parsed)))))))
    (testing "info escapes leading carriage return while keeping swatches when enabled"
      (let [{:keys [exit out err]} (run "info" "\r#3498db" "--no-color")]
        (is (= [0 ""] [exit err]))
        (is (not (str/includes? out "\r")))
        (is (str/includes? out "input        \\u000d#3498db")))
      (let [{:keys [exit out err]}
            (run {:tty? true :env {"COLORTERM" "truecolor"}}
                 "info" "\r#3498db" "--color" "always")]
        (is (= [0 ""] [exit err]))
        (is (not (str/includes? out "\r")))
        (is (str/includes? out "input        \\u000d#3498db"))
        (is (str/includes? out "\u001b[48;2;52;152;219m  \u001b[0m #3498db"))))
    (testing "warn-clipped! sanitizes control bytes in warnings"
      (let [{:keys [exit out err]}
            (run "convert" "\roklch(0.7 0.4 150)" "--no-color")]
        (is (= [0 "#00d600\n"] [exit out]))
        (is (not (str/includes? err "\r")))
        (is (str/includes? err
                           "\\u000doklch(0.7 0.4 150) is outside sRGB"))))
    (testing "invalid color errors sanitize stderr and keep multi-line hints"
      (let [{:keys [exit out err]}
            (run {:stdin (str ansi-payload "\n")} "info" "-" "--no-color")]
        (is (= [2 ""] [exit out]))
        (is (not (str/includes? err "\u001b")))
        (is (str/includes? err "\\u001b[31mMARKER\\u001b[0m"))
        (is (str/includes? err "\nAccepted colors:"))))
    (testing "unknown command errors sanitize control bytes"
      (let [{:keys [exit out err]} (run ansi-payload)]
        (is (= [2 ""] [exit out]))
        (is (not (str/includes? err "\u001b")))
        (is (str/includes? err "\\u001b[31mMARKER\\u001b[0m"))))))
