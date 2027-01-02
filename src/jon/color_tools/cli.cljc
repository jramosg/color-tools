(ns jon.color-tools.cli
  "Command-line interface to jon.color-tools.

   `run!` takes arguments and a process map, may read stdin or generate
   random colors, and returns the exit code with stdout and stderr text.
   jon.color-tools.main writes the returned text to the process streams."
  (:refer-clojure :exclude [run!])
  (:require
   [clojure.string :as str]
   [jon.color-tools.cli.commands :as commands]
   [jon.color-tools.cli.completions :as completions]
   [jon.color-tools.cli.output :as out]
   [jon.color-tools.cli.parse :as parse]))

(def version "1.5.0")

(def ^:private program "color-tools")

(def exit-ok 0)
(def exit-check-failed 1)
(def exit-usage 2)

;; =============================================================================
;; Options
;; =============================================================================

(def ^:private input-formats
  [:hex :name :rgb :rgba :hsl :hsv :oklab :oklch :kelvin])

(def ^:private option-table
  [{:id :to :long "--to" :short "-t" :arg "FORMAT"
    :choices out/color-formats
    :doc "Print colors in this format; see Formats"}
   {:id :format :long "--format" :short "-f" :arg "FORMAT"
    :complete [:text :json :edn :css]
    :doc "Output as text (default), json or edn"}
   {:id :json :long "--json" :doc "Same as --format json"}
   {:id :edn :long "--edn" :doc "Same as --format edn"}
   {:id :precision :long "--precision" :short "-p" :arg "N"
    :parse #(parse/parse-integer "--precision" 0 15 %)
    :doc "Round to N decimals; RGB/RGBA alpha keeps at least 3"}
   {:id :significant :long "--significant" :arg "N"
    :parse #(parse/parse-integer "--significant" 1 17 %)
    :doc "Round to N significant digits; RGB channels stay in range"}
   {:id :color :long "--color" :arg "WHEN"
    :choices [:auto :always :never]
    :doc "Show color swatches: auto (default), always or never"}
   {:id :no-color :long "--no-color" :doc "Same as --color never"}
   {:id :quiet :long "--quiet" :short "-q"
    :doc "Print nothing on stdout; use the exit code"}
   {:id :help :long "--help" :short "-h" :doc "Show help"}
   {:id :version :long "--version" :short "-V" :doc "Show the version"}
   {:id :ratio :long "--ratio" :short "-r" :arg "RATIO"
    :parse #(parse/parse-fraction "--ratio" %)
    :doc "Share of the second color, from 0 to 1 (default 0.5)"}
   {:id :mode :long "--mode" :short "-m" :arg "MODE"
    :complete [:light :dark :both :multiply :screen :overlay :alpha]
    :doc "Mode"}
   {:id :count :long "--count" :short "-n" :arg "N"
    :parse #(parse/parse-integer "--count" 1 nil %)
    :doc "How many colors to generate"}
   {:id :type :long "--type" :arg "TYPE"
    :choices commands/palette-types
    :doc "Palette type"}
   {:id :angle :long "--angle" :arg "DEGREES"
    :parse #(parse/parse-number "--angle" %)
    :doc "Hue step in degrees (default 30)"}
   {:id :steps :long "--steps" :arg "N"
    :parse #(parse/parse-integer "--steps" 1 nil %)
    :doc "How many colors in the gradient, at least 1 (default 5)"}
   {:id :space :long "--space" :arg "SPACE"
    :choices [:rgb :hsl :hsv]
    :doc "Interpolate in rgb (default), hsl or hsv"}
   {:id :at :long "--at" :arg "POSITION" :multi? true
    :parse (fn [s]
             (mapv #(parse/parse-fraction "--at" %) (str/split s #"," -1)))
    :doc "Position from 0 to 1 (default 0.5); repeatable"}
   {:id :level :long "--level" :short "-l" :arg "LEVEL"
    :choices [:aa :aa-large :aaa]
    :doc "aa (4.5:1, default), aa-large (3:1) or aaa (7:1)"}
   {:id :prefer :long "--prefer" :arg "ORDER"
    :choices [:best :first]
    :doc "Select the best contrast or first passing candidate"}
   {:id :on :long "--on" :arg "BACKGROUND"
    :parse (:parse commands/color-param)
    :doc "The background color"}
   {:id :prefix :long "--prefix" :arg "PREFIX"
    :doc "Custom property prefix (default --ct-)"}
   {:id :selector :long "--selector" :arg "SELECTOR"
    :doc "Selector of the CSS rule (default :root)"}
   {:id :dark-selector :long "--dark-selector" :arg "SELECTOR"
    :doc "With --mode both: selector of the dark rule"}
   {:id :vars :long "--vars"
    :doc "Name tokens as CSS custom properties"}
   {:id :metric :long "--metric" :arg "METRIC"
    :choices [:rgb :delta-e]
    :doc "rgb (default) or delta-e"}
   {:id :threshold :long "--threshold" :arg "N"
    :parse #(parse/parse-number "--threshold" 0 %)
    :doc "Threshold"}
   {:id :as :long "--as" :arg "FORMAT"
    :choices input-formats
    :doc "Require the input to be in this format"}])

(def ^:private option-specs
  "The option table, with a parser for each option that has :choices."
  (mapv (fn [{:keys [long choices] :as spec}]
          (cond-> spec
            choices (assoc :parse #(parse/parse-choice long choices %))))
        option-table))

(def ^:private global-options
  [:to :format :json :edn :precision :significant :color :no-color :quiet
   :help :version])

(def ^:private option-by-id
  (into {} (map (juxt :id identity)) option-specs))

(def ^:private option-by-flag
  (into {} (mapcat (fn [spec]
                     (for [flag [(:long spec) (:short spec)] :when flag]
                       [flag spec])))
        option-specs))

;; =============================================================================
;; Suggestions
;; =============================================================================

(defn- edit-distance [a b]
  (let [step (fn [previous ca]
               (reductions (fn [left [diagonal up cb]]
                             (min (inc left) (inc up)
                                  (cond-> diagonal (not= ca cb) inc)))
                           (inc (first previous))
                           (map vector previous (rest previous) b)))]
    (last (reduce step (range (inc (count b))) a))))

(defn- did-you-mean
  "A hint naming the candidate closest to `word`, if one is close."
  [word candidates]
  (let [[distance closest] (->> candidates
                                (map (juxt #(edit-distance word %) identity))
                                sort
                                first)]
    (when (and closest (<= distance 2))
      (str "Did you mean " closest "?"))))

;; =============================================================================
;; Commands and help
;; =============================================================================

(def ^:private command-by-name
  (into {} (mapcat (fn [command]
                     (for [n (cons (:name command) (:aliases command))]
                       [n command])))
        commands/commands))

(defn- command-options
  "A command can override an option's help, choices, parser or default."
  [command]
  (map (fn [entry]
         (cond
           (map? entry) (merge (option-by-id (:id entry)) entry)
           (vector? entry)
           (assoc (option-by-id (first entry)) :doc (second entry))
           :else (option-by-id entry)))
       (:opts command)))

(defn- usage-line [command]
  (str "Usage: " program " " (:name command)
       (str/join (map (fn [{:keys [label rest? optional? min]}]
                        (cond
                          rest? (str (str/join (repeat min (str " " label)))
                                     "...")
                          optional? (str " [" label "]")
                          :else (str " " label)))
                      (:params command)))
       " [options]"))

(defn- columns
  "Format rows of [left right] as two aligned, indented columns."
  [rows]
  (let [width (apply max 0 (map (comp count first) rows))]
    (str/join (map (fn [[left right]]
                     (str "  " left
                          (apply str (repeat (- width (count left)) " "))
                          "  " right "\n"))
                   rows))))

(defn- wrap
  "Join `words` with `separator` into lines of at most 78 characters,
   each starting with `indent`."
  [words separator indent]
  (let [fits? (fn [line word]
                (<= (+ (count indent) (count line) (count separator)
                       (count word))
                    78))]
    (->> (reduce (fn [lines word]
                   (if (and (seq lines) (fits? (peek lines) word))
                     (conj (pop lines) (str (peek lines) separator word))
                     (conj lines word)))
                 []
                 (map str words))
         (map #(str indent % "\n"))
         str/join)))

(defn- option-rows [specs]
  (map (fn [{:keys [long short arg doc]}]
         [(str (if short (str short ", ") "    ") long
               (when arg (str " " arg)))
          doc])
       specs))

(def ^:private global-option-help
  (columns (option-rows (map option-by-id global-options))))

(defn- top-help []
  (str program " " version
       " - convert, adjust and check colors from the terminal\n\n"
       "Usage: " program " <command> [arguments] [options]\n"
       "       " program " <color>...    same as '" program " info'\n\n"
       (str/join
        (for [[group title] commands/groups]
          (str title ":\n"
               (columns (for [command commands/commands
                              :when (= group (:group command))]
                          [(:name command) (:summary command)]))
               "\n")))
       "Options:\n" global-option-help "\n"
       "Formats (--to):\n" (wrap (map name out/color-formats) ", " "  ")
       "  Without --to, colors print as hex, or as rgba() when translucent.\n"
       "  hex8 is hex with an alpha channel, such as #3498db80."
       "\n\n"
       "Colors:\n"
       (str/join (map #(str "  " % "\n") parse/color-forms))
       "  Quote colors: # and () mean something to the shell.\n"
       "  Pass - in place of a color to read colors from stdin, one per"
       " line.\n\n"
       "Exit codes:\n"
       (columns [["0" "success"]
                 ["1" "a check failed, such as contrast below --level"]
                 ["2" "invalid input or usage"]])
       "\n"
       "Run '" program " help <command>' for arguments, options and"
       " examples.\n"
       "Run '" program " completions bash|zsh|fish' for a shell completion"
       " script.\n"))

(defn- command-help [command]
  (let [own (command-options command)]
    (str (usage-line command) "\n\n"
         (:summary command) ".\n"
         (when-let [doc (:doc command)] (str "\n" doc "\n"))
         (when (seq (:aliases command))
           (str "\nAlso available as: " (str/join ", " (:aliases command))
                "\n"))
         (when (seq own)
           (str "\nOptions:\n" (columns (option-rows own))))
         "\nGlobal options:\n"
         (columns (option-rows (remove (comp (set (map :id own)) :id)
                                       (map option-by-id global-options))))
         (when-let [examples (seq (:examples command))]
           (str "\nExamples:\n"
                (str/join (map #(str "  " program " " % "\n") examples))))
         (when-let [api (seq (:api command))]
           (str "\nLibrary functions:\n" (wrap api " " "  "))))))

(defn- unknown-command [word]
  (parse/usage-error
   (str "unknown command " (pr-str word))
   (str (some-> (did-you-mean word (keys command-by-name)) (str "\n"))
        "Run '" program " help' for the list of commands.")))

(defn- find-command [word]
  (or (command-by-name word)
      (throw (unknown-command word))))

;; =============================================================================
;; Argument parsing
;; =============================================================================

(defn- option-token?
  "True for -x and --name. A lone - means stdin and -30 is a number."
  [token]
  (and (str/starts-with? token "-")
       (not= "-" token)
       (not (re-matches #"-\.?\d.*" token))))

(defn- add-option! [opts {:keys [id parse multi?]} raw]
  (let [value ((or parse identity) raw)]
    (if multi?
      (update opts id (fnil into []) value)
      (assoc opts id value))))

(defn- unknown-option-hint [flag]
  (or (if (str/starts-with? flag "--")
        (did-you-mean flag (filter #(str/starts-with? % "--")
                                   (keys option-by-flag)))
        (when-let [match (first (filter #(and (not (str/starts-with? % "--"))
                                              (= (str/lower-case flag)
                                                 (str/lower-case %)))
                                        (keys option-by-flag)))]
          (str "Did you mean " match " (" (:long (option-by-flag match)) ")?")))
      (str "Run '" program " help' for options.")))

(defn- parse-argv!
  "Split argv into options and positional arguments. Options may come
   anywhere; -- ends them."
  [argv]
  (loop [tokens (seq argv)
         opts {}
         positional []]
    (let [[token & more] tokens]
      (cond
        (nil? token)
        {:opts opts :args positional}

        (= "--" token)
        {:opts opts :args (into positional more)}

        (option-token? token)
        (let [[flag inline] (if (str/starts-with? token "--")
                              (str/split token #"=" 2)
                              [token])
              spec (option-by-flag flag)]
          (cond
            (nil? spec)
            (throw (parse/usage-error
                    (str "unknown option " flag)
                    (unknown-option-hint flag)))

            (and (nil? (:arg spec)) inline)
            (throw (parse/usage-error (str flag " takes no value")))

            (nil? (:arg spec))
            (recur more (assoc opts (:id spec) true) positional)

            (some? inline)
            (recur more (add-option! opts spec inline) positional)

            (empty? more)
            (throw (parse/usage-error
                    (str flag " needs a value: " flag " " (:arg spec))))

            :else
            (recur (rest more) (add-option! opts spec (first more))
                   positional)))

        :else
        (recur more opts (conj positional token))))))

(defn- parse-format [command raw]
  (let [choices (if (:css? command)
                  [:text :json :edn :css]
                  [:text :json :edn])]
    (when (and (not (:css? command))
               (= "css" (str/lower-case (str/trim raw))))
      (throw (parse/usage-error
              (str "--format css is not available for '"
                   (:name command) "'"))))
    (parse/parse-choice "--format" choices raw)))

(defn- check-options
  "Reject options the command does not take, and pairs that contradict
   each other. Returns `opts` with command-dependent global options parsed."
  [command opts]
  (when (< 1 (count (filter opts [:format :json :edn])))
    (throw (parse/usage-error
            "use only one of --format, --json and --edn")))
  (when (and (:precision opts) (:significant opts))
    (throw (parse/usage-error
            "use --precision or --significant, not both")))
  (when (and (:color opts) (:no-color opts))
    (throw (parse/usage-error "use --color or --no-color, not both")))
  (let [allowed (into (set global-options)
                      (map :id)
                      (command-options command))]
    (when-let [id (some #(when-not (allowed %) %) (keys opts))]
      (throw (parse/usage-error
              (str (:long (option-by-id id)) " is not an option of '"
                   (:name command) "'")
              (str "Run '" program " help " (:name command)
                   "' for its options.")))))
  (let [opts (cond-> opts
               (some? (:format opts))
               (update :format #(parse-format command %)))]
    (when (and (= :css (:format opts))
               (not (out/css-color-formats (:to opts :hex))))
      (throw (parse/usage-error
              (str "--to " (name (:to opts)) " is not a CSS color;"
                   " use hex, hex8, rgb, rgba, hsl, oklab or oklch"))))
    opts))

;; =============================================================================
;; Binding arguments
;; =============================================================================

(defn- prepare-options
  "Validate command configuration once, before expanding stdin."
  [command args opts]
  (let [opts (check-options command opts)
        overrides (into {} (keep #(when (map? %) [(:id %) %]))
                        (:opts command))
        specs (command-options command)
        prepared
        (reduce
         (fn [result {:keys [id long choices required?] :as spec}]
           (let [value (get opts id)
                 parser (get-in overrides [id :parse])]
             (cond
               (some? value)
               (assoc result id
                      (cond
                        (and choices (not (keyword? value)))
                        (parse/parse-choice long choices value)
                        parser (parser value)
                        :else value))

               required?
               (throw (parse/usage-error
                       (str long " " (:arg spec) " is required")))

               (contains? spec :default) (assoc result id (:default spec))
               :else result)))
         opts specs)]
    (when-let [[id other value]
               (first (for [{:keys [id requires]} specs
                            :when (contains? prepared id)
                            [other value] requires
                            :when (not= value (get prepared other))]
                        [id other value]))]
      (throw (parse/usage-error
              (str (:long (option-by-id id)) " needs "
                   (:long (option-by-id other)) " " (name value)))))
    (when-let [check (:check-options command)]
      (check args prepared))
    prepared))

(declare bind!)

(defn- stdin-entries!
  "The non-blank lines of stdin, each tagged with its line number."
  [stdin]
  (->> (str/split-lines (stdin))
       (keep-indexed (fn [i line]
                       (when-not (str/blank? line)
                         {:text (str/trim line)
                          :source (str "stdin line " (inc i))})))
       vec))

(defn- expand-stdin!
  "Replace a - argument with the lines of stdin. In a variadic position
   the lines join the arguments of a single run. In a fixed position the
   command runs once per line. Returns the runs with how stdin was used."
  [command args stdin]
  (let [fixed-count (count (remove :rest? (:params command)))
        entries (mapv (fn [arg] {:text arg}) args)
        dashes (keep-indexed (fn [i arg] (when (= "-" arg) i)) args)]
    (cond
      (empty? dashes)
      {:runs [entries]}

      (next dashes)
      (throw (parse/usage-error "only one argument can be - (stdin)"))

      ;; Checked before reading stdin, which could wait on a terminal.
      (and (<= fixed-count (first dashes))
           (not-any? :rest? (:params command)))
      (throw (parse/usage-error "unexpected argument \"-\""
                                (usage-line command)))

      :else
      (let [i (first dashes)
            lines (stdin-entries! stdin)
            before (subvec entries 0 i)
            after (subvec entries (inc i))]
        (if (< i fixed-count)
          (do
            ;; With no lines there is no run to check the other arguments.
            (when (empty? lines)
              (bind! command (assoc entries i {:stdin? true}) :per-line))
            {:stdin :per-line
             :runs (mapv #(into (conj before %) after) lines)})
          {:stdin :inline
           :runs [(into (into before lines) after)]})))))

(defn- parse-entry!
  "Parse one argument. Errors in stdin input say which line."
  [param {:keys [text source]}]
  (try
    ((:parse param) text)
    (catch #?(:clj Exception :cljs :default) e
      (if (and source (parse/usage-error? e))
        (throw (parse/usage-error (str source ": " (ex-message e))
                                  (:hint (ex-data e))))
        (throw e)))))

(defn- check-arity
  "Reject a run with too few or too many entries for the command."
  [command entries stdin-mode]
  (let [fixed (remove :rest? (:params command))
        rest-param (first (filter :rest? (:params command)))
        required (count (remove :optional? fixed))
        extra (drop (count fixed) entries)
        usage (usage-line command)]
    (when (< (count entries) required)
      (throw (parse/usage-error
              (str "missing " (:label (nth fixed (count entries))))
              usage)))
    (when (and (not rest-param) (seq extra))
      (throw (parse/usage-error
              (str "unexpected argument " (pr-str (:text (first extra))))
              usage)))
    (when (and rest-param
               (< (count extra) (:min rest-param))
               (not (and (:each? command) (= :inline stdin-mode))))
      (throw (parse/usage-error
              (if (= 1 (:min rest-param))
                (str "missing " (:label rest-param))
                (str "expected at least " (:min rest-param) " "
                     (:label rest-param) " arguments"))
              usage)))))

(defn- bind!
  "Match the entries of one run to the command's parameters. Returns the
   fixed arguments as a map and the variadic ones as a vector. An entry
   marked :stdin? stands for stdin lines that never came and is skipped."
  [command entries stdin-mode]
  (check-arity command entries stdin-mode)
  (let [fixed (remove :rest? (:params command))
        rest-param (first (filter :rest? (:params command)))
        extra (drop (count fixed) entries)]
    [(into {} (keep (fn [[param entry]]
                      (when-not (:stdin? entry)
                        [(:key param) (parse-entry! param entry)])))
           (map vector fixed entries))
     (when rest-param
       (mapv #(parse-entry! rest-param %) extra))]))

(defn- run-once!
  "Run the command on one set of arguments. A command marked :each? runs
   once per variadic argument; a single argument gives a single result."
  [command entries opts stdin-mode]
  (let [[fixed more] (bind! command entries stdin-mode)
        rest-key (:key (first (filter :rest? (:params command))))
        handler (:run command)]
    (cond
      (and rest-key (:each? command))
      (let [results (mapv #(handler (assoc fixed rest-key %) opts) more)]
        (if (and (= 1 (count results)) (not= :inline stdin-mode))
          (first results)
          results))

      rest-key (handler (assoc fixed rest-key more) opts)
      :else (handler fixed opts))))

(defn- unwrap
  "Separate results from their verdicts. Returns [value all-passed?]."
  [result]
  (cond
    (commands/verdict? result)
    [(:value result) (:pass? result)]

    (vector? result)
    (let [unwrapped (map unwrap result)]
      [(mapv first unwrapped) (every? second unwrapped)])

    :else [result true]))

;; =============================================================================
;; Output
;; =============================================================================

(defn- output-format [opts]
  (cond
    (:json opts) :json
    (:edn opts) :edn
    :else (:format opts :text)))

(defn- ansi-mode
  "How to draw swatches: :truecolor, :256 or nil for none. NO_COLOR and
   FORCE_COLOR decide when --color is auto; otherwise swatches show only
   on a terminal."
  [opts {:keys [tty? env]}]
  (let [setting (if (:no-color opts) :never (:color opts :auto))
        forced (get env "FORCE_COLOR")
        on? (case setting
              :always true
              :never false
              (cond
                (seq (get env "NO_COLOR")) false
                (and (seq forced) (not= "0" forced)) true
                :else (and tty? (not= "dumb" (get env "TERM")))))]
    (when on?
      (if (#{"truecolor" "24bit"} (get env "COLORTERM"))
        :truecolor
        :256))))

(defn- single-theme
  "The one theme to print as CSS. Themes for colors read from stdin come
   as a list: one is fine, several would be rules that overwrite each
   other."
  [resolved]
  (cond
    (not (sequential? resolved)) resolved
    (= 1 (count resolved)) (first resolved)
    :else (throw (parse/usage-error
                  (str "--format css takes one color; got "
                       (count resolved))))))

(defn- render [value opts process]
  (let [fmt (output-format opts)
        resolved (out/resolve value (assoc opts :format fmt))]
    (case fmt
      :json (out/json resolved)
      :edn (out/edn resolved)
      :css (let [selector (:selector opts ":root")]
             (if (:dark resolved)
               (out/css-light-dark (:light resolved) (:dark resolved) selector
                                   (:dark-selector opts))
               (out/css resolved selector)))
      (out/text resolved (ansi-mode opts process)))))

;; =============================================================================
;; Entry point
;; =============================================================================

(defn- run-command! [command args opts process]
  (let [opts (prepare-options command args opts)
        {:keys [runs stdin]} (expand-stdin! command args (:stdin process))
        results (mapv #(run-once! command % opts stdin) runs)
        [value passed?] (unwrap (if (= :per-line stdin)
                                  results
                                  (first results)))
        output (cond-> value
                 (= :css (output-format opts)) single-theme)]
    {:exit (if passed? exit-ok exit-check-failed)
     :out (if (:quiet opts) "" (render output opts process))
     :err ""}))

(defn- with-completion-choices [spec]
  (cond-> spec
    (and (not (:choices spec)) (:complete spec))
    (assoc :choices (:complete spec))))

(defn- completion-options [command]
  (let [options (concat (map option-by-id global-options)
                        (command-options command))
        by-id (into {} (map (juxt :id identity)) options)]
    (map (fn [id]
           (cond-> (with-completion-choices (by-id id))
             (and (= :format id) (not (:css? command)))
             (update :choices #(vec (remove #{:css} %)))))
         (distinct (map :id options)))))

(def ^:private completions-usage
  (str "Usage: " program " completions bash|zsh|fish"))

(defn- completion-script
  "The completion script for the shell named by `args`."
  [args]
  (when (not= 1 (count args))
    (throw (parse/usage-error
            (if (empty? args)
              "missing SHELL"
              (str "unexpected argument " (pr-str (second args))))
            completions-usage)))
  (completions/script
   (parse/parse-choice "SHELL" completions/shells (first args))
   {:commands (concat (mapcat (fn [command]
                                (map #(assoc command :name %)
                                     (cons (:name command)
                                           (:aliases command))))
                              commands/commands)
                      [{:name "help" :summary "Show help"}
                       {:name "completions"
                        :summary "Print a shell completion script"}])
    :global-options (map (comp with-completion-choices option-by-id)
                         global-options)
    :command-options
    (into {"help" (map (comp with-completion-choices option-by-id)
                       global-options)
           "completions" [(option-by-id :help)]}
          (for [command commands/commands
                n (cons (:name command) (:aliases command))]
            [n (completion-options command)]))
    :options (map with-completion-choices option-specs)
    :first-arguments (into {"help" (concat (map :name commands/commands)
                                           ["completions"])
                            "completions" completions/shells}
                           (keep (fn [{:keys [name params]}]
                                   (when-let [choices (:choices
                                                       (first params))]
                                     [name choices])))
                           commands/commands)}))

(defn- color-word?
  "True when `word` can stand where a command goes: a color, or - for
   colors on stdin."
  [word]
  (or (= "-" word)
      (nil? (:error (parse/try-color word)))))

(defn- completions-help []
  (str completions-usage "\n\n"
       "Print a shell completion script.\n\n"
       "Examples:\n"
       "  source <(" program " completions bash)\n"
       "  source <(" program " completions zsh)\n"
       "  " program " completions fish > ~/.config/fish/completions/"
       program ".fish\n"))

(defn- help-for
  "Help for the command `word` names. A color stands for info, as it does
   in place of a command."
  [word]
  (cond
    (= "completions" word) (completions-help)
    (command-by-name word) (command-help (command-by-name word))
    (color-word? word) (command-help (command-by-name "info"))
    :else (throw (unknown-command word))))

(defn- check-completion-options [opts]
  (when-let [id (first (keys opts))]
    (throw (parse/usage-error
            (str (:long (option-by-id id))
                 " is not an option of 'completions'")
            completions-usage))))

(defn- dispatch! [argv process]
  (let [{:keys [opts args]} (parse-argv! argv)
        [word & more] args]
    (cond
      (:version opts)
      {:exit exit-ok :out (str program " " version "\n") :err ""}

      (or (nil? word) (and (= "help" word) (empty? more)))
      {:exit exit-ok :out (top-help) :err ""}

      (= ["help" "help"] [word (first more)])
      {:exit exit-ok :out (top-help) :err ""}

      (or (= "help" word) (:help opts))
      {:exit exit-ok
       :out (help-for (if (= "help" word) (first more) word))
       :err ""}

      (= "completions" word)
      (do (check-completion-options opts)
          {:exit exit-ok :out (completion-script more) :err ""})

      ;; A color where a command goes is shorthand for info.
      (and (not (command-by-name word)) (= "-" word))
      (run-command! (command-by-name "info") (vec args) opts process)

      (not (command-by-name word))
      (let [{:keys [error]} (parse/try-color word)]
        (cond
          (nil? error)
          (run-command! (command-by-name "info") (vec args) opts process)

          (or (not= "not a color" error)
              (str/starts-with? (str/trim word) "#"))
          (throw (parse/usage-error
                  (str "invalid color " (pr-str word) ": " error)
                  parse/color-hint))

          :else
          (run-command! (find-command word) (vec more) opts process)))

      :else
      (run-command! (find-command word) (vec more) opts process))))

(defn- sanitize-multiline [s]
  (str/join "\n" (map out/escape-control-chars (str/split s #"\n" -1))))

(defn run!
  "Run the CLI, reading stdin or generating random colors when requested.
   `argv` is the argument vector. `process` describes the
   outside world:

   - :stdin, a function that returns all of standard input as a string
   - :tty?, whether stdout is a terminal
   - :env, a map of environment variables

   Returns {:exit code :out text :err text}. Usage errors and bad input
   exit with 2 and a message on stderr, never a stack trace."
  [argv process]
  (try
    (let [warnings (volatile! [])
          result (binding [commands/*warn* #(vswap! warnings conj %)]
                   (dispatch! argv process))]
      (assoc result :err
             (str (:err result)
                  (str/join (map #(str program ": warning: "
                                       (out/escape-control-chars %) "\n")
                                 (distinct @warnings))))))
    (catch #?(:clj Throwable :cljs :default) e
      {:exit exit-usage
       :out ""
       :err (str program ": "
                 (if (parse/usage-error? e)
                   (str (out/escape-control-chars (ex-message e))
                        (some->> (:hint (ex-data e))
                                 sanitize-multiline
                                 (str "\n")))
                   (str "unexpected error: "
                        (out/escape-control-chars
                         (or (ex-message e) (str e)))))
                 "\n")})))

(def run
  "Compatibility alias for run!. New callers should use its effectful name."
  run!)
