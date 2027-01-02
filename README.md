# jon/color-tools

A color toolkit for Clojure and ClojureScript. Convert formats, manipulate
colors, generate palettes, check contrast, and build accessible theme tokens.

[![Clojars Project](https://img.shields.io/clojars/v/com.github.jramosg/color-tools.svg)](https://clojars.org/com.github.jramosg/color-tools)
[![cljdoc badge](https://cljdoc.org/badge/com.github.jramosg/color-tools)](https://cljdoc.org/d/com.github.jramosg/color-tools)

## [Live Demo](https://color-tools.jonramos.dev/)

Try the color picker, format converter, gradient generator, WCAG contrast
checker, and color harmonies.

For coding assistants, see the [guide to using the library](doc/coding-agents.md).

## Features

- Convert hex, RGB, RGBA, HSL, HSV, Lab, Oklab and OKLCh colors.
- Adjust lightness, saturation and hue, or mix and blend colors.
- Generate harmonies, tint/shade scales and multi-stop gradients.
- Check WCAG contrast, find accessible colors and generate theme tokens.
- Compare colors with RGB distance or CIE76 Delta E.
- Convert color temperatures between Kelvin and RGB.
- Run color operations from a terminal or script with the
  [`color-tools` CLI](doc/cli.md).

Run the same API on Clojure (JVM), ClojureScript (browser or Node.js),
or Babashka.

## Run the Demo

You need Node.js, npm and Java. From the repository root, start the
server with live reloading:

```bash
# from the repository root
cd demo
npm install
npx shadow-cljs watch app
# open http://localhost:8080
```

For a production build:

```bash
# from the repository root
cd demo
npm install
npx shadow-cljs release app
# then serve the generated files:
python3 -m http.server --directory public 8000
# or
npx http-server public -p 8000
# open http://localhost:8000
```

See the [demo README](demo/README.md) for its file layout.

## Installation

Add the following dependency to your `deps.edn`:

```clojure
{:deps {com.github.jramosg/color-tools {:mvn/version "1.5.0"}}}
```

Or for Leiningen, add to your `project.clj`:

```clojure
[com.github.jramosg/color-tools "1.5.0"]
```

## Quick Start

```clojure
(require '[jon.color-tools :as color])

;; Convert between formats - universal conversion functions
(color/->rgb "#ff5733")        ; hex to RGB
;=> [255 87 51]

(color/->rgb [255 87 51])      ; RGB vector (passthrough)
;=> [255 87 51]

(color/->rgb "rgb(255, 87, 51)") ; CSS RGB string to RGB
;=> [255 87 51]

(color/->hex [255 87 51])      ; RGB to hex
;=> "#ff5733"

(color/->hex "#ff5733")        ; hex (passthrough)
;=> "#ff5733"

(color/->hex "rgba(255, 87, 51, 0.8)") ; CSS RGBA string to hex
;=> "#ff5733"

;; Manipulate colors
(color/lighten "#ff5733" 0.2)
;=> "#ffab99"

(color/darken [255 87 51] 0.3)
;=> [153 27 0]

;; Generate palettes
(color/triadic "#ff5733")
;=> ["#33ff57" "#5733ff"]

;; Check accessibility
(color/accessible? "#000000" "#ffffff")
;=> true

(color/contrast-ratio "#ff5733" "#ffffff")
;=> 3.15

;; Generate accessible UI tokens from a brand color
(def theme (color/accessible-theme "#3498db" {:mode :light :level :aa}))

(:primary theme)
;=> "#3498db"

(:on-primary theme)
;=> "#000000"

(color/theme->css-vars theme)
;=> {"--ct-primary" "#3498db", "--ct-on-primary" "#000000", ...}
```

## Command Line

Use `color-tools` on Node.js, Babashka or the JVM to convert colors, generate
palettes and themes, or check contrast from shell scripts and CI.

```bash
color-tools contrast '#3498db' '#ffffff' --level aa   # exits 1: 3.15:1
color-tools convert '#3498db' --to oklch
color-tools palette '#3498db' --type triadic
color-tools gradient '#ff0000' '#0000ff' --steps 10 --space hsl
color-tools theme '#3498db' --mode dark --format css > theme.css
```

Choose terminal text, JSON or EDN output, and pass `-` to read colors from
stdin. See the [CLI guide](doc/cli.md) for installation and command examples.

## Documentation

- [Introduction](doc/intro.md): library scope, design philosophy, format preservation, and performance guidance.
- [Tutorial](doc/tutorial.md): [color formats and CSS strings](doc/tutorial.md#color-formats), [universal and format-specific conversions](doc/tutorial.md#basic-conversions), [manipulation](doc/tutorial.md#chapter-2-color-manipulation), [accessibility and contrast](doc/tutorial.md#chapter-3-accessibility-and-contrast), [palettes](doc/tutorial.md#chapter-4-palette-generation), and [color analysis](doc/tutorial.md#chapter-5-color-analysis).
- [Workflow Guide](doc/workflow-guide.md): [blending modes](doc/workflow-guide.md#color-blending-modes), [tints, shades, and tones](doc/workflow-guide.md#tints-shades-and-tones), [alpha compositing](doc/workflow-guide.md#alpha-blending-and-compositing), [interpolation and gradients](doc/workflow-guide.md#color-interpolation-and-gradients), [Delta E](doc/workflow-guide.md#perceptual-color-difference), [Oklab and OKLCh](doc/workflow-guide.md#oklab-lightness), [Kelvin temperature](doc/workflow-guide.md#color-temperature-kelvin), and [accessible themes](doc/workflow-guide.md#accessible-theme-generation).
- [API Reference](doc/api-reference.md): [`Color` records](doc/api-reference.md#color-records-and-universal-conversion), [CSS color inputs](doc/api-reference.md#color-inputs), [`mix`](doc/api-reference.md#mix), [Oklab conversion](doc/api-reference.md#rgb-oklab), and [color names](doc/api-reference.md#names-and-temperature).
- [CLI Guide](doc/cli.md): installation, output formats, stdin piping, and shell recipes.

## API Documentation

Key namespaces:

- `jon.color-tools` - Main API with all color manipulation functions
- `jon.color-tools.cli` - The command-line interface; see the
  [CLI guide](doc/cli.md)

## Development

### Running Tests

The shared `.cljc` tests run on Clojure, ClojureScript and Babashka:

```bash
# Clojure (JVM)
clojure -T:build test

# ClojureScript (Node.js)
clojure -M:test-cljs

# Babashka
bb test
```

The ClojureScript run needs Node.js on your `PATH`.

CI also compares JVM results directly with ClojureScript compiled for Node:

```bash
clojure -M:test-parity
```

The command generates deterministic cases with seed `141113`, runs the same
inputs on both runtimes and compares their outputs. Strings and booleans must
match exactly; numeric results allow a relative and absolute tolerance of
`1e-9`. It covers conversions, adjustments, palettes, gradients, blending,
themes and contrast, including the regressions from #134 and #137.

After each run, inspect `target/runtime-parity/` for the generated inputs,
results and differences. A mismatch fails the command and CI job and reports
the input with both results. Tests with known expected values check the
mathematical results. Keep generated parity files out of commits.

Run the CLI from the checkout with `bin/color-tools` or `clojure -M:cli`.
Compile the Node.js entry point with `clojure -M:npm`.

### Code Quality

#### Formatting

Install [cljfmt](https://github.com/weavejester/cljfmt), then format the
Clojure source and tests:

```bash
cljfmt fix
```

#### Linting

Install [clj-kondo](https://github.com/clj-kondo/clj-kondo), then lint the
source and tests:

```bash
clj-kondo --lint src test
```

### Building

```bash
# Run CI pipeline and build JAR
clojure -T:build ci

# Install locally
clojure -T:build install

# Deploy to Clojars (requires CLOJARS_USERNAME and CLOJARS_PASSWORD)
clojure -T:build deploy
```

### Publishing to npm

Publish the CLI as `@jramosg/color-tools`. You need the
Clojure CLI, Java, Node.js 18 or newer, npm, and an npm account with
publishing access to the `jramosg` organization.

Check that the version in `npm/package.json` matches `build.clj` and the
`version` definition in `src/jon/color_tools/cli.cljc`. For later releases,
update all three together. Choose a version you have not published before.

From the repository root, build and smoke-test the CLI:

```bash
clojure -M:npm
test/cli-smoke.sh node npm/color-tools.js
```

The generated `npm/color-tools.js` is ignored by Git; rebuild it for every
release. `npm/LICENSE` is a copy of the root `LICENSE`, so the package
carries its license; keep the two identical.

Enter the package directory, check your npm login, and preview the package:

```bash
cd npm
npm whoami
npm pack --dry-run
```

Run `npm login` if needed. Confirm the preview lists `color-tools.js`,
`LICENSE`, `README.md` and `package.json`, then publish:

```bash
npm publish --access public
```

Verify the published version and run the package from the registry. Do this
outside `npm/`, where `npx` would pick the local package instead:

```bash
cd ..
npm view @jramosg/color-tools version
npx --yes @jramosg/color-tools help
```

See the [npm publishing documentation](https://docs.npmjs.com/cli/v11/commands/npm-publish/)
for authentication and publishing options.

## Supported Platforms

- **Clojure (JVM)**: Supports the full API
- **ClojureScript**: Supports the full API in browsers and Node.js
- **Babashka**: Supports the full API; `bb test` runs the shared suite in CI

## Contributing

Open issues, feature requests, or pull requests on
[GitHub](https://github.com/jramosg/color-tools).

## Acknowledgements

The API draws on these projects:

- [Sass color functions](https://sass-lang.com/documentation/modules/color) - Color manipulation and modern color spaces
- [Chroma.js](https://gka.github.io/chroma.js/) for JavaScript - Color scales, interpolation, and Delta E calculations
- [colorsys](https://github.com/vaab/colour) for Python - Color space conversions and color picking algorithms

## Roadmap

See [the roadmap](https://github.com/jramosg/color-tools/issues/81) for
planned color spaces, CLI tools and API changes.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for version history and changes.

## License

Copyright © 2025 Jon

Distributed under the Eclipse Public License version 1.0.

The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v10.html

## CI / Deployment

GitHub Actions runs checks on each branch. To deploy to Clojars, use a
`[deploy]` commit on `master` or run the deployment workflow from GitHub.

### Automatic Deployment

Deployments run from the `master` branch after the Checks workflow completes
and the commit message contains `[deploy]`.

Example:

```bash
git commit -m "Release version 1.1.0 [deploy]"
git push origin master
```

### Manual Deployment

To deploy from GitHub, open the "Deploy to Clojars" workflow and click
"Run workflow".

**Requirements:**

- Ensure `CLOJARS_USERNAME` and `CLOJARS_PASSWORD` are set in the repository secrets
- For automatic deploys, include `[deploy]` in your commit message when pushing to `master`
