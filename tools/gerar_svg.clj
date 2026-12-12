;; gerar_svg.clj — regenera assets/grafico.svg a partir do código.
;;
;; O gráfico é montado à mão em src/ara343/svg.clj (determinístico
;; byte a byte). Rode com `clojure -M tools/gerar_svg.clj`; o CI
;; regenera e confere com `git diff --exit-code assets/grafico.svg`.
(require '[ara343.svg :as svg])

(spit "assets/grafico.svg" (svg/gerar-grafico-svg) :encoding "UTF-8")
(println "assets/grafico.svg regenerado.")
