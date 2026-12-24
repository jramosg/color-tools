# color-tools

Check WCAG contrast in CI, generate light and dark CSS themes, and convert
colors from the terminal. You can try it with Node.js 18 or later.

```bash
npx @jramosg/color-tools contrast '#3498db' '#ffffff' --level aa
```

The pair measures `3.15:1`. The command exits with status `1` because the
pair falls short of WCAG AA for normal text.

A global install puts the `color-tools` command on your `PATH`.

```bash
npm install --global @jramosg/color-tools
color-tools convert '#3498db' --to oklch
color-tools palette '#3498db' --type triadic
color-tools gradient '#ff0000' '#0000ff' --steps 10 --space hsl
color-tools theme '#3498db' --mode both --format css > theme.css
```

The package contains one compiled file and has no runtime package
dependencies. Add `--json` for structured output in scripts.
Exit codes are `0` for success, `1` for a failed check and `2` for invalid
input or usage.

Run `color-tools help` for the commands, or read the
[CLI guide](https://github.com/jramosg/color-tools/blob/master/doc/cli.md).

This package provides the CLI for the Clojure and ClojureScript color library.

[Source](https://github.com/jramosg/color-tools) ·
[Live demo](https://color-tools.jonramos.dev/) ·
[Clojure library](https://clojars.org/com.github.jramosg/color-tools) ·
[API docs](https://cljdoc.org/d/com.github.jramosg/color-tools)
