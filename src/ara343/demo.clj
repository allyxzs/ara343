(ns ara343.demo
  "Demonstração determinística do ARA 343 (saída do comando demo)."
  (:require [clojure.string]
            [ara343.algebra :as alg]
            [ara343.caracteres :as car]
            [ara343.grupos :as gr]
            [ara343.representacoes :as reps]))

(defn- fmt [complexo]
  (alg/formatar-complexo complexo))

(defn- dims-texto [grupo]
  (clojure.string/join ", " (map :dimensao (reps/irreduciveis grupo))))

(defn demo-texto []
  (let [s3 (gr/grupo "s3")
        s4 (gr/grupo "s4")
        v4 (gr/grupo "v4")
        c4 (gr/grupo "c4")
        d4 (gr/grupo "d4")
        padrao (reps/representacao s3 "padrao")
        permutacao (reps/representacao s3 "permutacao")
        regular (reps/representacao s3 "regular")
        chi1-c4 (reps/representacao c4 "chi1")
        linhas
        ["ARA 343 — Teoria das Representações em Clojure"
         "\"A simetria, em matrizes.\""
         ""
         "== Tabela de caracteres de S3 (ordem 6) =="
         (car/tabela-texto s3)
         (str "linhas ortonormais <χi, χj> = δij: "
              (if (car/ortogonalidade-linhas? s3) "sim" "não")
              " · colunas ortogonais: "
              (if (car/ortogonalidade-colunas? s3) "sim" "não"))
         ""
         "== Decomposições em S3 =="
         (str "permutação = " (car/decomposicao-texto s3 permutacao))
         (str "regular    = " (car/decomposicao-texto s3 regular))
         (str "Σ (dim ρi)² = 1² + 1² + 2² = "
              (car/soma-quadrados-dimensoes s3) " = |S3|")
         ""
         "== Critério de irredutibilidade: <χ, χ> = 1 =="
         (str "<χ, χ> da padrão     = "
              (fmt (car/produto-interno s3 padrao padrao))
              "  → irredutível")
         (str "<χ, χ> da permutação = "
              (fmt (car/produto-interno s3 permutacao permutacao))
              "  → redutível (duas componentes)")
         (str "comutante da padrão: dimensão "
              (car/dimensao-comutante-padrao-s3)
              " (só múltiplos da identidade — lema de Schur)")
         ""
         "== Tabela de caracteres de S4 (ordem 24) =="
         (car/tabela-texto s4)
         (str "regular de S4 = "
              (car/decomposicao-texto s4 (reps/representacao s4 "regular")))
         ""
         "== Outros grupos =="
         (str "V4 (ordem 4): irredutíveis de dimensões " (dims-texto v4)
              "; Σ dim² = " (car/soma-quadrados-dimensoes v4))
         (str "C4: caráter de χ₁ nas classes e, r, r², r³: "
              (clojure.string/join
                ", " (map fmt (car/carater c4 chi1-c4))))
         (str "D4 (ordem 8): irredutíveis de dimensões " (dims-texto d4)
              "; Σ dim² = " (car/soma-quadrados-dimensoes d4))
         (str "S4: Σ dim² = " (car/soma-quadrados-dimensoes s4)
              " = |S4|")
         ""
         "Feito por allyxzs."]]
    (str (clojure.string/join "\n" linhas) "\n")))
