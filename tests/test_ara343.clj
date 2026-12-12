(ns test-ara343
  "Testes do ARA 343, harness próprio (sem framework externo).

  Rode com `make test`. Sai com código 0 se tudo passar, 1 se algo
  falhar."
  (:require [clojure.string]
            [ara343.algebra :as alg]
            [ara343.caracteres :as car]
            [ara343.demo :as demo]
            [ara343.grupos :as gr]
            [ara343.json :as json]
            [ara343.representacoes :as reps]
            [ara343.svg :as svg]))

(def total (atom 0))
(def falhas (atom 0))

(defn verifica [descricao condicao]
  (swap! total inc)
  (when-not condicao
    (swap! falhas inc)
    (println (str "FALHOU: " descricao))))

(defn perto [descricao esperado obtido]
  (verifica (str descricao " (esperado " (alg/formatar-complexo esperado)
                 ", obtido " (alg/formatar-complexo obtido) ")")
            (alg/perto? esperado obtido 1.0e-9)))

(defn valores-perto [descricao esperados obtidos]
  (verifica descricao
            (and (= (count esperados) (count obtidos))
                 (every? true? (map #(alg/perto? %1 %2 1.0e-9)
                                    esperados obtidos)))))

(defn reais [& xs] (mapv alg/c xs))

;; ------------------------------------------------------------------
;; Álgebra
;; ------------------------------------------------------------------

(defn testes-algebra []
  (perto "i² = -1" (alg/c -1) (alg/c* alg/i-c alg/i-c))
  (perto "(1+i)(1-i) = 2" (alg/c 2)
         (alg/c* (alg/c 1 1) (alg/c 1 -1)))
  (verifica "i^5 = i" (= (alg/c-potencia-i 5) alg/i-c))
  (verifica "formatar i" (= "i" (alg/formatar-complexo alg/i-c)))
  (verifica "formatar -i" (= "-i" (alg/formatar-complexo (alg/c 0 -1))))
  (verifica "formatar 2+3i"
            (= "2+3i" (alg/formatar-complexo (alg/c 2 3))))
  (let [a (alg/matriz-real [[1 2] [3 4]])
        b (alg/matriz-real [[5 6] [7 8]])]
    (verifica "multiplicação de matrizes"
              (alg/matriz-perto? (alg/m* a b)
                                 (alg/matriz-real [[19 22] [43 50]])))
    (perto "traço" (alg/c 5) (alg/traco a)))
  (verifica "posto de [[1 2] [2 4]] é 1"
            (= 1 (alg/posto [[1 2] [2 4]])))
  (verifica "posto da identidade 3x3 é 3"
            (= 3 (alg/posto [[1 0 0] [0 1 0] [0 0 1]]))))

;; ------------------------------------------------------------------
;; Grupos e classes
;; ------------------------------------------------------------------

(defn testes-grupos []
  (doseq [[chave ordem] [["s3" 6] ["s4" 24] ["v4" 4] ["c4" 4] ["d4" 8]]]
    (let [grupo (gr/grupo chave)]
      (verifica (str (:nome grupo) " tem ordem " ordem)
                (= ordem (:ordem grupo)))
      (verifica (str "classes de " (:nome grupo) " somam a ordem")
                (= ordem (reduce + 0 (map :tamanho (:classes grupo)))))
      (verifica (str "número de classes de " (:nome grupo)
                     " = número de irredutíveis")
                (= (count (:classes grupo))
                   (count (reps/irreduciveis grupo))))))
  (verifica "tamanhos das classes de S3 são 1, 3, 2"
            (= [1 3 2] (mapv :tamanho (:classes (gr/grupo "s3")))))
  (verifica "tamanhos das classes de S4 são 1, 6, 3, 8, 6"
            (= [1 6 3 8 6] (mapv :tamanho (:classes (gr/grupo "s4")))))
  (verifica "tamanhos das classes de D4 são 1, 1, 2, 2, 2"
            (= [1 1 2 2 2] (mapv :tamanho (:classes (gr/grupo "d4")))))
  (verifica "V4 e C4 são abelianos: toda classe é unitária"
            (every? (fn [chave]
                      (every? #(= 1 (:tamanho %))
                              (:classes (gr/grupo chave))))
                    ["v4" "c4"]))
  (verifica "sinal de transposição é -1"
            (= -1 (gr/sinal [1 0 2])))
  (verifica "sinal de 3-ciclo é +1"
            (= 1 (gr/sinal [1 2 0])))
  (verifica "sinal de 4-ciclo é -1"
            (= -1 (gr/sinal [1 2 3 0])))
  (verifica "composição e inversa"
            (let [p [1 2 0]]
              (= [0 1 2] (gr/compor p (gr/inversa p))))))

;; ------------------------------------------------------------------
;; Representações são homomorfismos
;; ------------------------------------------------------------------

(defn homomorfismo? [grupo rep]
  (every? true?
          (for [g (:elementos grupo)
                h (:elementos grupo)]
            (alg/matriz-perto?
              ((:matriz rep) (gr/compor g h))
              (alg/m* ((:matriz rep) g) ((:matriz rep) h))
              1.0e-9))))

(defn testes-homomorfismos []
  (doseq [chave ["s3" "v4" "c4" "d4"]]
    (let [grupo (gr/grupo chave)]
      (doseq [rep (reps/representacoes grupo)]
        (verifica (str (:nome rep) " de " (:nome grupo)
                       " é homomorfismo")
                  (homomorfismo? grupo rep)))))
  ;; S4: 24x24 pares × matrizes até 24x24 (regular) é pesado;
  ;; conferimos as irredutíveis e a permutação em todos os pares.
  (let [grupo (gr/grupo "s4")]
    (doseq [rep (concat (reps/irreduciveis grupo)
                        [(reps/representacao grupo "permutacao")])]
      (verifica (str (:nome rep) " de S4 é homomorfismo")
                (homomorfismo? grupo rep)))))

;; ------------------------------------------------------------------
;; Tabelas de caracteres
;; ------------------------------------------------------------------

(defn tabela-esperada [chave esperada]
  (let [grupo (gr/grupo chave)
        {:keys [linhas]} (car/tabela grupo)]
    (doseq [[linha valores] (map vector linhas esperada)]
      (valores-perto (str "tabela de " (:nome grupo) ": "
                          (:nome (:rep linha)))
                     valores (:valores linha)))))

(defn testes-tabelas []
  (tabela-esperada "s3" [(reais 1 1 1)
                         (reais 1 -1 1)
                         (reais 2 0 -1)])
  (tabela-esperada "v4" [(reais 1 1 1 1)
                         (reais 1 1 -1 -1)
                         (reais 1 -1 1 -1)
                         (reais 1 -1 -1 1)])
  (tabela-esperada "s4" [(reais 1 1 1 1 1)
                         (reais 1 -1 1 1 -1)
                         (reais 2 0 2 -1 0)
                         (reais 3 1 -1 0 -1)
                         (reais 3 -1 -1 0 1)])
  (tabela-esperada "d4" [(reais 1 1 1 1 1)
                         (reais 1 1 1 -1 -1)
                         (reais 1 1 -1 1 -1)
                         (reais 1 1 -1 -1 1)
                         (reais 2 -2 0 0 0)])
  (tabela-esperada "c4" [(reais 1 1 1 1)
                         [(alg/c 1) alg/i-c (alg/c -1) (alg/c 0 -1)]
                         (reais 1 -1 1 -1)
                         [(alg/c 1) (alg/c 0 -1) (alg/c -1) alg/i-c]])
  (doseq [chave (gr/nomes-grupos)]
    (let [grupo (gr/grupo chave)]
      (verifica (str "linhas da tabela de " (:nome grupo)
                     " são ortonormais")
                (car/ortogonalidade-linhas? grupo))
      (verifica (str "colunas da tabela de " (:nome grupo)
                     " são ortogonais")
                (car/ortogonalidade-colunas? grupo))
      (verifica (str "Σ dim² = |" (:nome grupo) "|")
                (= (:ordem grupo)
                   (car/soma-quadrados-dimensoes grupo))))))

;; ------------------------------------------------------------------
;; Decomposições e critério de irredutibilidade
;; ------------------------------------------------------------------

(defn multiplicidade-de [grupo rep chave-irred]
  (or (:multiplicidade
        (first (filter #(= chave-irred (:chave (:irredutivel %)))
                       (car/multiplicidades grupo rep))))
      0))

(defn testes-decomposicoes []
  (let [s3 (gr/grupo "s3")
        permutacao (reps/representacao s3 "permutacao")
        regular (reps/representacao s3 "regular")
        padrao (reps/representacao s3 "padrao")]
    (verifica "permutação de S3 = trivial + padrão"
              (= "trivial + padrão"
                 (car/decomposicao-texto s3 permutacao)))
    (verifica "regular de S3 = trivial + sinal + 2·padrão"
              (= "trivial + sinal + 2·padrão"
                 (car/decomposicao-texto s3 regular)))
    (perto "<χ, χ> da padrão de S3 é 1" (alg/c 1)
           (car/produto-interno s3 padrao padrao))
    (perto "<χ, χ> da permutação de S3 é 2" (alg/c 2)
           (car/produto-interno s3 permutacao permutacao))
    (perto "<χ, χ> da regular de S3 é 6" (alg/c 6)
           (car/produto-interno s3 regular regular))
    (verifica "comutante da padrão de S3 tem dimensão 1 (Schur)"
              (= 1 (car/dimensao-comutante-padrao-s3))))
  ;; A regular de qualquer grupo contém cada irredutível com
  ;; multiplicidade igual à sua dimensão.
  (doseq [chave (gr/nomes-grupos)]
    (let [grupo (gr/grupo chave)
          regular (reps/representacao grupo "regular")]
      (doseq [irred (reps/irreduciveis grupo)]
        (verifica (str "regular de " (:nome grupo) " contém "
                       (:nome irred) " com multiplicidade "
                       (:dimensao irred))
                  (= (:dimensao irred)
                     (multiplicidade-de grupo regular
                                        (:chave irred)))))))
  ;; Permutação de C4 é a regular (ação livre e transitiva).
  (let [c4 (gr/grupo "c4")]
    (verifica "permutação de C4 = soma das quatro irredutíveis"
              (= 4 (count (car/multiplicidades
                            c4 (reps/representacao c4 "permutacao"))))))
  ;; Caráter da permutação conta pontos fixos.
  (let [s4 (gr/grupo "s4")
        permutacao (reps/representacao s4 "permutacao")]
    (valores-perto "caráter da permutação de S4 = pontos fixos"
                   (reais 4 2 0 1 0)
                   (car/carater s4 permutacao))))

;; ------------------------------------------------------------------
;; JSON, SVG e demo
;; ------------------------------------------------------------------

(defn testes-json-svg-demo []
  (verifica "JSON escapa aspas"
            (= "\"a\\\"b\"" (json/codificar "a\"b")))
  (verifica "JSON objeto"
            (= "{\"aceita\": true}"
               (json/codificar (array-map "aceita" true))))
  (verifica "JSON lista"
            (= "[1, 0.5]" (json/codificar [1 0.5])))
  (let [grafico (svg/gerar-grafico-svg)]
    (verifica "grafico.svg começa com <svg"
              (clojure.string/starts-with? grafico "<svg"))
    (verifica "grafico.svg termina com quebra de linha"
              (clojure.string/ends-with? grafico "</svg>\n"))
    (verifica "grafico.svg é determinístico"
              (= grafico (svg/gerar-grafico-svg)))
    (let [arquivo (slurp "assets/grafico.svg" :encoding "UTF-8")]
      (verifica "assets/grafico.svg é byte a byte o gerador"
                (= arquivo grafico))))
  (let [texto (demo/demo-texto)]
    (verifica "demo menciona o ARA 343"
              (clojure.string/includes? texto "ARA 343"))
    (verifica "demo mostra a decomposição da regular de S3"
              (clojure.string/includes?
                texto "regular    = trivial + sinal + 2·padrão"))
    (verifica "demo é determinístico"
              (= texto (demo/demo-texto)))))

(defn -main [& _]
  (testes-algebra)
  (testes-grupos)
  (testes-homomorfismos)
  (testes-tabelas)
  (testes-decomposicoes)
  (testes-json-svg-demo)
  (println (str "\n" (- @total @falhas) "/" @total " testes passaram"))
  (when (pos? @falhas)
    (println (str @falhas " falha(s)!")))
  (System/exit (if (zero? @falhas) 0 1)))
