(ns ara343.representacoes
  "Representações matriciais concretas dos grupos do ARA 343.

  Uma representação é um mapa {:chave :nome :dimensao :irredutivel
  :matriz}, onde :matriz leva cada elemento do grupo (uma permutação)
  à sua matriz de complexos. Várias são definidas pelas imagens dos
  geradores e estendidas ao grupo inteiro por busca em largura —
  se as relações do grupo não forem respeitadas, a construção falha."
  (:require [ara343.algebra :as alg]
            [ara343.grupos :as gr]))

;; ------------------------------------------------------------------
;; Construção a partir dos geradores
;; ------------------------------------------------------------------

(defn rep-de-geradores
  "Estende imagens de geradores {permutação matriz} a um homomorfismo
  do grupo inteiro. Lança exceção se houver inconsistência (ou seja,
  se as matrizes não respeitarem as relações do grupo)."
  [grupo imagens]
  (let [e (gr/identidade-perm (:n grupo))
        dim (count (first (vals imagens)))]
    (loop [fila [e]
           mapa {e (alg/identidade dim)}]
      (if (empty? fila)
        (do
          (when (not= (count mapa) (:ordem grupo))
            (throw (ex-info "Geradores não geram o grupo inteiro."
                            {:grupo (:chave grupo)})))
          mapa)
        (let [atual (first fila)
              [fila mapa]
              (reduce (fn [[fila mapa] [gerador matriz]]
                        (let [produto (gr/compor gerador atual)
                              imagem (alg/m* matriz (get mapa atual))]
                          (cond
                            (not (contains? mapa produto))
                            [(conj fila produto) (assoc mapa produto imagem)]

                            (alg/matriz-perto? (get mapa produto) imagem)
                            [fila mapa]

                            :else
                            (throw (ex-info
                                     "Matrizes não respeitam as relações do grupo."
                                     {:grupo (:chave grupo)
                                      :elemento produto})))))
                      [(vec (rest fila)) mapa]
                      imagens)]
          (recur fila mapa))))))

(defn- rep [chave nome dimensao irredutivel matriz-fn]
  {:chave chave
   :nome nome
   :dimensao dimensao
   :irredutivel irredutivel
   :matriz matriz-fn})

(defn- rep-por-mapa [chave nome dimensao irredutivel mapa]
  (rep chave nome dimensao irredutivel (fn [elemento] (get mapa elemento))))

;; ------------------------------------------------------------------
;; Representações universais: trivial, sinal, permutação, regular
;; ------------------------------------------------------------------

(defn rep-trivial [grupo]
  (rep "trivial" "trivial" 1 true
       (fn [_] [[alg/um-c]])))

(defn rep-sinal [grupo]
  (rep "sinal" "sinal" 1 true
       (fn [elemento] [[(alg/c (gr/sinal elemento))]])))

(defn matriz-permutacao
  "Matriz de permutação: envia o vetor da base e_j em e_{p(j)}."
  [p]
  (let [n (count p)]
    (mapv (fn [i]
            (mapv (fn [j] (if (= i (nth p j)) alg/um-c alg/zero-c))
                  (range n)))
          (range n))))

(defn rep-permutacao [grupo]
  (rep "permutacao" "permutação" (:n grupo) false
       (fn [elemento] (matriz-permutacao elemento))))

(defn rep-regular
  "Representação regular à esquerda: o grupo age sobre si mesmo por
  multiplicação; a base é indexada pelos elementos do grupo."
  [grupo]
  (let [elementos (:elementos grupo)
        indice (zipmap elementos (range))]
    (rep "regular" "regular" (:ordem grupo) false
         (fn [x]
           (mapv (fn [i]
                   (mapv (fn [j]
                           (if (= i (get indice
                                         (gr/compor x (nth elementos j))))
                             alg/um-c
                             alg/zero-c))
                         (range (:ordem grupo))))
                 (range (:ordem grupo)))))))

;; ------------------------------------------------------------------
;; A representação padrão de S3 (dimensão 2)
;; ------------------------------------------------------------------

(def ^:private raiz3-2 (/ (Math/sqrt 3.0) 2.0))

(def mapa-padrao-s3
  "Padrão de S3: (0 1 2) age como rotação de 120° e (0 1) como
  reflexão no eixo x. É a ação de S3 no plano x+y+z=0."
  (rep-de-geradores
    (gr/grupo "s3")
    {[1 2 0] (alg/matriz-real [[-0.5 (- raiz3-2)]
                               [raiz3-2 -0.5]])
     [1 0 2] (alg/matriz-real [[1 0]
                               [0 -1]])}))

(defn matriz-padrao-s3 [permutacao-de-3]
  (get mapa-padrao-s3 permutacao-de-3))

;; ------------------------------------------------------------------
;; S4: padrão 3D, padrão ⊗ sinal e a bidimensional
;; ------------------------------------------------------------------

(defn matriz-padrao-s4
  "Padrão de S4: ação no hiperplano x0+x1+x2+x3=0, na base
  f_i = e_i - e_3 (i = 0,1,2). As entradas são inteiras."
  [p]
  (mapv (fn [i]
          (mapv (fn [j]
                  (alg/c (- (if (= (nth p j) i) 1 0)
                            (if (= (nth p 3) i) 1 0))))
                (range 3)))
        (range 3)))

(def ^:private emparelhamentos
  "Os três emparelhamentos de {0,1,2,3} em dois pares."
  [#{#{0 1} #{2 3}}
   #{#{0 2} #{1 3}}
   #{#{0 3} #{1 2}}])

(defn permutacao-emparelhamentos
  "Ação de S4 nos três emparelhamentos: um homomorfismo S4 -> S3
  (o núcleo é o V4 normal). Compondo com a padrão de S3 obtemos a
  irredutível bidimensional de S4."
  [p]
  (mapv (fn [emparelhamento]
          (let [imagem (set (map (fn [par] (set (map #(nth p %) par)))
                                 emparelhamento))]
            (.indexOf emparelhamentos imagem)))
        emparelhamentos))

;; ------------------------------------------------------------------
;; Registros por grupo
;; ------------------------------------------------------------------

(defn- irreduciveis-s3 [grupo]
  [(rep-trivial grupo)
   (rep-sinal grupo)
   (rep-por-mapa "padrao" "padrão" 2 true mapa-padrao-s3)])

(defn- irreduciveis-s4 [grupo]
  [(rep-trivial grupo)
   (rep-sinal grupo)
   (rep "bidimensional" "bidimensional" 2 true
        (fn [elemento]
          (matriz-padrao-s3 (permutacao-emparelhamentos elemento))))
   (rep "padrao" "padrão" 3 true matriz-padrao-s4)
   (rep "padrao-sinal" "padrão ⊗ sinal" 3 true
        (fn [elemento]
          (alg/m-escala (gr/sinal elemento) (matriz-padrao-s4 elemento))))])

(defn- irreduciveis-v4 [grupo]
  (let [a [1 0 3 2]
        b [2 3 0 1]
        um-d (fn [chave nome sinal-a sinal-b]
               (rep-por-mapa chave nome 1 true
                             (rep-de-geradores
                               grupo
                               {a [[(alg/c sinal-a)]]
                                b [[(alg/c sinal-b)]]})))]
    [(rep-trivial grupo)
     (um-d "chi1" "χ₁" 1 -1)
     (um-d "chi2" "χ₂" -1 1)
     (um-d "chi3" "χ₃" -1 -1)]))

(defn- irreduciveis-c4 [grupo]
  (let [r [1 2 3 0]]
    (mapv (fn [k]
            (rep-por-mapa (str "chi" k)
                          (nth ["trivial (χ₀)" "χ₁" "χ₂" "χ₃"] k)
                          1 true
                          (rep-de-geradores
                            grupo
                            {r [[(alg/c-potencia-i k)]]})))
          (range 4))))

(defn- irreduciveis-d4 [grupo]
  (let [r [1 2 3 0]
        s [0 3 2 1]
        um-d (fn [chave nome sinal-r sinal-s]
               (rep-por-mapa chave nome 1 true
                             (rep-de-geradores
                               grupo
                               {r [[(alg/c sinal-r)]]
                                s [[(alg/c sinal-s)]]})))]
    [(rep-trivial grupo)
     (um-d "chi-r" "χᵣ" 1 -1)
     (um-d "chi-s" "χₛ" -1 1)
     (um-d "chi-rs" "χᵣₛ" -1 -1)
     (rep-por-mapa "padrao" "padrão" 2 true
                   (rep-de-geradores
                     grupo
                     {r (alg/matriz-real [[0 -1] [1 0]])
                      s (alg/matriz-real [[1 0] [0 -1]])}))]))

(defn irreduciveis
  "As representações irredutíveis do grupo, na ordem da tabela."
  [grupo]
  (case (:chave grupo)
    "s3" (irreduciveis-s3 grupo)
    "s4" (irreduciveis-s4 grupo)
    "v4" (irreduciveis-v4 grupo)
    "c4" (irreduciveis-c4 grupo)
    "d4" (irreduciveis-d4 grupo)))

(defn representacoes
  "Todas as representações nomeadas do grupo: irredutíveis primeiro,
  depois permutação e regular."
  [grupo]
  (into (irreduciveis grupo)
        [(rep-permutacao grupo)
         (rep-regular grupo)]))

(defn representacao [grupo chave]
  (first (filter #(= chave (:chave %)) (representacoes grupo))))

(defn nomes-representacoes [grupo]
  (mapv :chave (representacoes grupo)))
