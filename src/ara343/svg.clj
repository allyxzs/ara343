(ns ara343.svg
  "Gráfico SVG gerado à mão pelo próprio projeto: a tabela de
  caracteres de S3 como grade colorida. Determinístico byte a byte
  e terminado com quebra de linha."
  (:require [clojure.string]
            [ara343.algebra :as alg]
            [ara343.caracteres :as car]
            [ara343.grupos :as gr]))

(defn- cor-celula
  "Cor da célula pelo valor do caráter: verde positivo, vermelho
  negativo, cinza zero; intensidade cresce com o módulo."
  [[re _im]]
  (cond
    (< (Math/abs re) 1.0e-9) "#30363d"
    (>= re 1.5) "#238636"
    (pos? re) "#3fb950"
    (<= re -1.5) "#b62324"
    :else "#f85149"))

(defn- texto [x y tamanho cor conteudo & {:keys [ancora negrito]
                                          :or {ancora "middle"}}]
  (str "  <text x=\"" x "\" y=\"" y "\" fill=\"" cor
       "\" font-family=\"monospace\" font-size=\"" tamanho "\""
       (when negrito " font-weight=\"bold\"")
       " text-anchor=\"" ancora "\">" conteudo "</text>"))

(defn gerar-grafico-svg []
  (let [grupo (gr/grupo "s3")
        {:keys [classes linhas]} (car/tabela grupo)
        x0 70
        largura-nome 190
        largura-coluna 150
        y0 118
        altura-linha 58
        cabecalho [(str "<svg xmlns=\"http://www.w3.org/2000/svg\" "
                        "width=\"760\" height=\"400\" "
                        "viewBox=\"0 0 760 400\">")
                   "  <rect width=\"760\" height=\"400\" fill=\"#0d1117\"/>"
                   (texto 380 44 22 "#e6edf3"
                          "Tabela de caracteres de S3" :negrito true)
                   (texto 380 72 14 "#8b949e"
                          "χ(g) = traço de ρ(g), constante nas classes de conjugação")]
        linha-cabecalho
        (into [(texto (+ x0 (/ largura-nome 2)) (+ y0 24) 15 "#8b949e"
                      "representação")]
              (map-indexed
                (fn [j classe]
                  (texto (+ x0 largura-nome (* j largura-coluna)
                            (/ largura-coluna 2))
                         (+ y0 24) 15 "#58a6ff"
                         (str (:rotulo classe)
                              "  (" (:tamanho classe) ")")))
                classes))
        linhas-svg
        (vec
          (mapcat
            (fn [i {:keys [rep valores]}]
              (let [y (+ y0 (* (inc i) altura-linha))]
                (into [(str "  <rect x=\"" x0 "\" y=\"" (- y 34)
                            "\" width=\"" largura-nome
                            "\" height=\"48\" rx=\"8\" fill=\"#161b22\"/>")
                       (texto (+ x0 (/ largura-nome 2)) (+ y 2) 17
                              "#e6edf3" (:nome rep))]
                      (mapcat
                        (fn [j valor]
                          (let [x (+ x0 largura-nome
                                     (* j largura-coluna))]
                            [(str "  <rect x=\"" (+ x 6) "\" y=\""
                                  (- y 34) "\" width=\""
                                  (- largura-coluna 12)
                                  "\" height=\"48\" rx=\"8\" fill=\""
                                  (cor-celula valor) "\"/>")
                             (texto (+ x (/ largura-coluna 2)) (+ y 4)
                                    20 "#ffffff"
                                    (alg/formatar-complexo valor)
                                    :negrito true)]))
                        (range (count valores)) valores))))
            (range (count linhas)) linhas))
        rodape [(texto 380 378 13 "#8b949e"
                       "ARA 343 — Teoria das Representações em Clojure")
                "</svg>"]]
    (str (clojure.string/join "\n"
                              (concat cabecalho linha-cabecalho
                                      linhas-svg rodape))
         "\n")))
