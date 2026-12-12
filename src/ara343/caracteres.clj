(ns ara343.caracteres
  "Caracteres, produto interno, ortogonalidade e decomposição.

  O caráter de uma representação ρ é χ(g) = traço(ρ(g)). Ele é
  constante nas classes de conjugação, e o produto interno
  <χ, ψ> = (1/|G|) Σ_g χ(g)·conj(ψ(g))
  conta multiplicidades: se ρ ≅ ⊕ mᵢρᵢ, então mᵢ = <χ, χᵢ>."
  (:require [clojure.string]
            [ara343.algebra :as alg]
            [ara343.grupos :as gr]
            [ara343.representacoes :as reps]))

(defn carater-elemento
  "χ(g) para um elemento g."
  [rep elemento]
  (alg/traco ((:matriz rep) elemento)))

(defn carater
  "Valores do caráter nas classes de conjugação, na ordem da tabela."
  [grupo rep]
  (mapv (fn [classe]
          (carater-elemento rep (:representante classe)))
        (:classes grupo)))

(defn produto-interno
  "<χ, ψ> somando sobre todos os elementos do grupo."
  [grupo rep-a rep-b]
  (alg/c-escala (/ 1.0 (:ordem grupo))
                (reduce alg/c+ alg/zero-c
                        (map (fn [g]
                               (alg/c* (carater-elemento rep-a g)
                                       (alg/c-conj
                                         (carater-elemento rep-b g))))
                             (:elementos grupo)))))

(defn produto-interno-valores
  "<χ, ψ> a partir dos valores nas classes (ponderados pelos
  tamanhos das classes)."
  [grupo valores-a valores-b]
  (alg/c-escala (/ 1.0 (:ordem grupo))
                (reduce alg/c+ alg/zero-c
                        (map (fn [classe va vb]
                               (alg/c-escala (:tamanho classe)
                                             (alg/c* va (alg/c-conj vb))))
                             (:classes grupo) valores-a valores-b))))

(defn multiplicidades
  "Decomposição de uma representação nas irredutíveis:
  [{:irredutivel rep :multiplicidade m} ...] (só m > 0)."
  [grupo rep]
  (vec (for [irred (reps/irreduciveis grupo)
             :let [m (alg/inteiro-proximo
                       (produto-interno grupo rep irred))]
             :when (and m (pos? m))]
         {:irredutivel irred :multiplicidade m})))

(defn decomposicao-texto
  "\"trivial + 2·padrão\" a partir das multiplicidades."
  [grupo rep]
  (let [partes (map (fn [{:keys [irredutivel multiplicidade]}]
                      (if (= 1 multiplicidade)
                        (:nome irredutivel)
                        (str multiplicidade "·" (:nome irredutivel))))
                    (multiplicidades grupo rep))]
    (if (seq partes)
      (clojure.string/join " + " partes)
      "0")))

(defn soma-quadrados-dimensoes
  "Σ (dim ρᵢ)² sobre as irredutíveis — deve ser |G|."
  [grupo]
  (reduce + 0 (map (fn [r] (* (:dimensao r) (:dimensao r)))
                   (reps/irreduciveis grupo))))

(defn tabela
  "Tabela de caracteres: {:classes [...] :linhas [{:rep :valores}]}."
  [grupo]
  {:classes (:classes grupo)
   :linhas (mapv (fn [rep]
                   {:rep rep :valores (carater grupo rep)})
                 (reps/irreduciveis grupo))})

(defn ortogonalidade-linhas?
  "As linhas da tabela são ortonormais: <χᵢ, χⱼ> = δᵢⱼ."
  [grupo]
  (let [irreds (reps/irreduciveis grupo)]
    (every? true?
            (for [a irreds
                  b irreds]
              (alg/perto? (produto-interno grupo a b)
                          (if (= (:chave a) (:chave b))
                            alg/um-c
                            alg/zero-c)
                          1.0e-9)))))

(defn ortogonalidade-colunas?
  "As colunas da tabela são ortogonais: para classes C ≠ D,
  Σᵢ χᵢ(C)·conj(χᵢ(D)) = 0; para C = D, a soma é |G|/|C|."
  [grupo]
  (let [{:keys [classes linhas]} (tabela grupo)
        n (count classes)]
    (every? true?
            (for [i (range n)
                  j (range n)]
              (let [soma (reduce alg/c+ alg/zero-c
                                 (map (fn [{:keys [valores]}]
                                        (alg/c* (nth valores i)
                                                (alg/c-conj
                                                  (nth valores j))))
                                      linhas))
                    esperado (if (= i j)
                               (alg/c (/ (:ordem grupo)
                                         (:tamanho (nth classes i))))
                               alg/zero-c)]
                (alg/perto? soma esperado 1.0e-9))))))

(defn dimensao-comutante-padrao-s3
  "Lema de Schur na prática: a dimensão do espaço das matrizes reais
  2x2 que comutam com toda a representação padrão de S3.

  X = [[a b] [c d]] comutar com a reflexão diag(1,-1) força b = c = 0;
  comutar também com a rotação de 120° força a = d. Logo o comutante
  são só os múltiplos da identidade: dimensão 1. Aqui resolvemos o
  sistema linear 8x4 (X·ρ(g) - ρ(g)·X = 0 para os dois geradores)
  por eliminação de Gauss e devolvemos 4 - posto."
  []
  (let [geradores [[1 2 0] [1 0 2]]
        ;; incógnitas a b c d; equações de X·M - M·X = 0
        equacoes (vec
                   (mapcat
                     (fn [g]
                       (let [m (reps/matriz-padrao-s3 g)
                             ;; partes reais (as matrizes são reais)
                             mr (mapv (fn [linha] (mapv first linha)) m)
                             [[m00 m01] [m10 m11]] mr]
                         ;; linha 0: [b*m10 - c*m01,
                         ;;           a*m01 + b*m11 - m00*b - m01*d]
                         ;; linha 1: [c*m00 + d*m10 - m10*a - m11*c,
                         ;;           c*m01 - b*m10]
                         [[0.0 m10 (- m01) 0.0]
                          [m01 (- m11 m00) 0.0 (- m01)]
                          [(- m10) 0.0 (- m00 m11) m10]
                          [0.0 (- m10) m01 0.0]]))
                     geradores))]
    (- 4 (alg/posto equacoes))))

(defn- preencher [s largura]
  (let [s (str s)]
    (if (>= (count s) largura)
      s
      (str s (apply str (repeat (- largura (count s)) " "))))))

(defn- centrar [s largura]
  (let [s (str s)
        falta (max 0 (- largura (count s)))
        esquerda (quot falta 2)]
    (str (apply str (repeat esquerda " "))
         s
         (apply str (repeat (- falta esquerda) " ")))))

(defn tabela-texto
  "Tabela de caracteres em texto alinhado (demo e CLI)."
  [grupo]
  (let [{:keys [classes linhas]} (tabela grupo)
        largura-nome (max 14 (inc (apply max (map #(count (:nome (:rep %)))
                                                  linhas))))
        largura-coluna 13
        cabecalho (str (preencher "classe" largura-nome)
                       (apply str (map (fn [classe]
                                         (centrar (str (:rotulo classe)
                                                       " (" (:tamanho classe)
                                                       ")")
                                                  largura-coluna))
                                       classes)))
        corpo (map (fn [{:keys [rep valores]}]
                     (str (preencher (:nome rep) largura-nome)
                          (apply str (map (fn [v]
                                            (centrar
                                              (alg/formatar-complexo v)
                                              largura-coluna))
                                          valores))))
                   linhas)]
    (clojure.string/join
      "\n"
      (map clojure.string/trimr (cons cabecalho corpo)))))
