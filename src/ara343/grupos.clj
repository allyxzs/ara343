(ns ara343.grupos
  "Grupos finitos pequenos como permutações.

  Uma permutação de {0, ..., n-1} é um vetor de imagens:
  p[i] é para onde i vai. A composição (compor p q) aplica q e
  depois p, como na leitura usual de funções."
  (:require [clojure.string]))

;; ------------------------------------------------------------------
;; Permutações
;; ------------------------------------------------------------------

(defn identidade-perm [n] (vec (range n)))

(defn compor
  "Composição de permutações: aplica q primeiro, depois p."
  [p q]
  (mapv (fn [i] (nth p (nth q i))) (range (count p))))

(defn inversa [p]
  (reduce (fn [inv i] (assoc inv (nth p i) i))
          (vec (repeat (count p) 0))
          (range (count p))))

(defn ciclos
  "Decomposição em ciclos disjuntos (só ciclos de comprimento > 1),
  cada ciclo começando pelo menor elemento."
  [p]
  (loop [restantes (set (range (count p)))
         resultado []]
    (if (empty? restantes)
      resultado
      (let [inicio (apply min restantes)
            ciclo (loop [atual inicio
                         acc []]
                    (if (and (seq acc) (= atual inicio))
                      acc
                      (recur (nth p atual) (conj acc atual))))]
        (recur (reduce disj restantes ciclo)
               (if (> (count ciclo) 1)
                 (conj resultado ciclo)
                 resultado))))))

(defn tipo-ciclos
  "Tipo de ciclos: comprimentos dos ciclos (incluindo pontos fixos),
  em ordem decrescente. Ex.: transposição em S3 -> [2 1]."
  [p]
  (let [cs (ciclos p)
        fixos (- (count p) (reduce + 0 (map count cs)))]
    (vec (sort > (concat (map count cs) (repeat fixos 1))))))

(defn sinal
  "Sinal da permutação: +1 se par, -1 se ímpar."
  [p]
  (let [transposicoes (reduce + 0 (map (fn [c] (dec (count c)))
                                       (ciclos p)))]
    (if (even? transposicoes) 1 -1)))

(defn pontos-fixos [p]
  (count (filter (fn [i] (= i (nth p i))) (range (count p)))))

(defn notacao-ciclos
  "Notação de ciclos legível: \"e\", \"(0 1)\", \"(0 1 2)(3 4)\"."
  [p]
  (let [cs (ciclos p)]
    (if (empty? cs)
      "e"
      (apply str (map (fn [c] (str "(" (clojure.string/join " " c) ")"))
                      cs)))))

(defn todas-permutacoes
  "Todas as permutações de {0..n-1}, em ordem lexicográfica."
  [n]
  (letfn [(permuta [restantes]
            (if (empty? restantes)
              [[]]
              (vec (mapcat (fn [x]
                             (map (fn [resto] (into [x] resto))
                                  (permuta (remove #(= % x) restantes))))
                           restantes))))]
    (permuta (vec (range n)))))

(defn fecho
  "Subgrupo gerado pelos geradores (busca em largura a partir da
  identidade), na ordem em que os elementos são descobertos."
  [n geradores]
  (loop [fila [(identidade-perm n)]
         vistos #{(identidade-perm n)}
         ordem [(identidade-perm n)]]
    (if (empty? fila)
      ordem
      (let [atual (first fila)
            novos (for [g geradores
                        :let [produto (compor g atual)]
                        :when (not (contains? vistos produto))]
                    produto)]
        (recur (into (vec (rest fila)) novos)
               (into vistos novos)
               (into ordem novos))))))

;; ------------------------------------------------------------------
;; Classes de conjugação
;; ------------------------------------------------------------------

(defn conjugado [g x]
  (compor g (compor x (inversa g))))

(defn classes-conjugacao
  "Classes de conjugação de um grupo (lista de elementos), na ordem
  em que aparecem os primeiros representantes."
  [elementos]
  (loop [restantes (vec elementos)
         resultado []]
    (if (empty? restantes)
      resultado
      (let [x (first restantes)
            classe (vec (distinct (map #(conjugado % x) elementos)))
            conjunto (set classe)]
        (recur (vec (remove conjunto restantes))
               (conj resultado classe))))))

;; ------------------------------------------------------------------
;; Os grupos do ARA 343
;; ------------------------------------------------------------------

(defn- rotulos-simetrico [elementos mapa-tipos]
  (fn [classe]
    (get mapa-tipos (tipo-ciclos (first classe)) "?")))

(def ^:private definicoes
  {;; S3: simetrias do triângulo, ordem 6.
   "s3" {:nome "S3"
         :descricao "grupo simétrico de 3 elementos (simetrias do triângulo)"
         :n 3
         :elementos (todas-permutacoes 3)
         :rotulo-classe (rotulos-simetrico
                          nil {[1 1 1] "e" [2 1] "(0 1)" [3] "(0 1 2)"})
         :ordem-classes {[1 1 1] 0 [2 1] 1 [3] 2}}
   ;; S4: simetrias do tetraedro, ordem 24.
   "s4" {:nome "S4"
         :descricao "grupo simétrico de 4 elementos (simetrias do tetraedro)"
         :n 4
         :elementos (todas-permutacoes 4)
         :rotulo-classe (rotulos-simetrico
                          nil {[1 1 1 1] "e" [2 1 1] "(0 1)"
                               [2 2] "(0 1)(2 3)" [3 1] "(0 1 2)"
                               [4] "(0 1 2 3)"})
         :ordem-classes {[1 1 1 1] 0 [2 1 1] 1 [2 2] 2 [3 1] 3 [4] 4}}
   ;; V4: grupo de Klein, ordem 4, abeliano.
   "v4" {:nome "V4"
         :descricao "grupo de Klein (quatro elementos, abeliano)"
         :n 4
         :elementos [[0 1 2 3] [1 0 3 2] [2 3 0 1] [3 2 1 0]]
         :nomes-elementos {[0 1 2 3] "e" [1 0 3 2] "a"
                           [2 3 0 1] "b" [3 2 1 0] "c"}
         :rotulo-classe (fn [classe]
                          (get {[0 1 2 3] "e" [1 0 3 2] "a"
                                [2 3 0 1] "b" [3 2 1 0] "c"}
                               (first classe) "?"))}
   ;; C4: cíclico de ordem 4 (rotações do quadrado).
   "c4" {:nome "C4"
         :descricao "grupo cíclico de ordem 4 (rotações do quadrado)"
         :n 4
         :elementos (let [r [1 2 3 0]
                          r2 (compor r r)
                          r3 (compor r r2)]
                      [(identidade-perm 4) r r2 r3])
         :nomes-elementos (let [r [1 2 3 0]
                                r2 (compor r r)
                                r3 (compor r r2)]
                            {(identidade-perm 4) "e" r "r" r2 "r²" r3 "r³"})
         :rotulo-classe (let [r [1 2 3 0]
                              r2 (compor r r)
                              r3 (compor r r2)
                              nomes {(identidade-perm 4) "e" r "r"
                                     r2 "r²" r3 "r³"}]
                          (fn [classe] (get nomes (first classe) "?")))}
   ;; D4: diedral de ordem 8 (simetrias do quadrado).
   "d4" {:nome "D4"
         :descricao "grupo diedral de ordem 8 (simetrias do quadrado)"
         :n 4
         :elementos (let [r [1 2 3 0]
                          s [0 3 2 1]
                          r2 (compor r r)
                          r3 (compor r r2)]
                      [(identidade-perm 4) r2 r r3
                       s (compor r2 s) (compor r s) (compor r3 s)])
         :nomes-elementos (let [r [1 2 3 0]
                                s [0 3 2 1]
                                r2 (compor r r)
                                r3 (compor r r2)]
                            {(identidade-perm 4) "e" r "r" r2 "r²" r3 "r³"
                             s "s" (compor r s) "rs"
                             (compor r2 s) "r²s" (compor r3 s) "r³s"})
         :rotulo-classe (fn [classe]
                          (let [r [1 2 3 0]
                                s [0 3 2 1]
                                r2 (compor r r)
                                r3 (compor r r2)
                                nomes {(identidade-perm 4) "e"
                                       r2 "r²"
                                       r "{r, r³}"
                                       r3 "{r, r³}"
                                       s "reflexões (eixos)"
                                       (compor r2 s) "reflexões (eixos)"
                                       (compor r s) "reflexões (diagonais)"
                                       (compor r3 s) "reflexões (diagonais)"}]
                            (get nomes (first classe) "?")))}})

(defn- montar-grupo [chave definicao]
  (let [elementos (:elementos definicao)
        classes (classes-conjugacao elementos)
        classes (if-let [ordem (:ordem-classes definicao)]
                  (vec (sort-by (fn [classe]
                                  (get ordem
                                       (tipo-ciclos (first classe)) 99))
                                classes))
                  classes)]
    (assoc definicao
           :chave chave
           :ordem (count elementos)
           :classes (mapv (fn [classe]
                            {:elementos classe
                             :tamanho (count classe)
                             :rotulo ((:rotulo-classe definicao) classe)
                             :representante (first classe)})
                          classes))))

(def grupos
  "Registro dos grupos disponíveis, por chave de CLI (\"s3\", \"v4\"...)."
  (into {} (map (fn [[chave definicao]]
                  [chave (montar-grupo chave definicao)])
                definicoes)))

(defn grupo [chave]
  (get grupos chave))

(defn nomes-grupos []
  (vec (sort (keys grupos))))

(defn nome-elemento
  "Nome legível de um elemento: nome próprio se houver, senão a
  notação de ciclos."
  [grupo elemento]
  (get (:nomes-elementos grupo) elemento (notacao-ciclos elemento)))
