(ns resume.squint
  "Compiles ClojureScript to plain JavaScript with Squint at build time."
  (:require [babashka.fs :as fs]
            [babashka.process :as p]))

(def ^:private version "0.16.216")

(defn- compile-source [source]
  (fs/with-temp-dir [dir {:prefix "resume-squint-"}]
    (spit (str (fs/path dir "in.cljs")) source)
    (p/shell {:dir (str dir) :out :string :err :string}
             "npx" "--yes" (str "squint-cljs@" version)
             "compile" "in.cljs" "--elide-imports" "--elide-exports"
             "--output-dir" "out")
    (slurp (str (fs/path dir "out" "in.mjs")))))

(def compile-string
  "Compile SOURCE to JavaScript with no imports or exports, ready to inline.
  The source must not call squint-cljs/core: its import is elided.
  Memoized, so the dev server compiles once rather than on every reload."
  (memoize compile-source))
