(ns ara343.main
  "Interface de linha de comando do ARA 343.
  Linguagem principal: Clojure.

  Comandos:
    ara343 --version                        mostra a versão
    ara343 demo                             demonstração completa
    ara343 tabela <grupo>                   tabela de caracteres
    ara343 carater <grupo> <representacao>  caráter nas classes
    ara343 decompor <grupo> <representacao> decomposição em irredutíveis
    ara343 classes <grupo>                  classes de conjugação
    ara343 serve [--port 3430]              servidor web em 127.0.0.1

  Grupos: s3, s4, v4, c4, d4. Uso inválido imprime a ajuda em pt-BR
  e sai com código 1."
  (:require [clojure.string]
            [ara343.algebra :as alg]
            [ara343.caracteres :as car]
            [ara343.demo :as demo]
            [ara343.grupos :as gr]
            [ara343.representacoes :as reps]
            [ara343.web :as web])
  (:gen-class))

(def versao "ARA 343 1.0.0")

(defn- ajuda []
  (clojure.string/join
    "\n"
    ["ARA 343 — Teoria das Representações em Clojure"
     "\"A simetria, em matrizes.\""
     ""
     "Uso:"
     "  ara343 --version                        mostra a versão"
     "  ara343 demo                             demonstração completa"
     "  ara343 tabela <grupo>                   tabela de caracteres"
     "  ara343 carater <grupo> <representacao>  caráter nas classes"
     "  ara343 decompor <grupo> <representacao> decomposição em irredutíveis"
     "  ara343 classes <grupo>                  classes de conjugação"
     "  ara343 serve [--port 3430]              servidor web em 127.0.0.1"
     ""
     (str "Grupos: " (clojure.string/join ", " (gr/nomes-grupos)) ".")
     "Ex.: ara343 decompor s3 regular"]))

(defn- erro-uso [mensagem]
  (binding [*out* *err*]
    (println (str "Erro: " mensagem))
    (println)
    (println (ajuda)))
  1)

(defn- grupo-ou-nil [chave]
  (gr/grupo chave))

(defn- erro-grupo [chave]
  (erro-uso (str "grupo desconhecido: " chave ". Disponíveis: "
                 (clojure.string/join ", " (gr/nomes-grupos)) ".")))

(defn- erro-representacao [grupo chave]
  (erro-uso (str "representação desconhecida: " chave
                 " para o grupo " (:nome grupo) ". Disponíveis: "
                 (clojure.string/join
                   ", " (reps/nomes-representacoes grupo)) ".")))

(defn- comando-tabela [chave]
  (if-let [grupo (grupo-ou-nil chave)]
    (do
      (println (str "Tabela de caracteres de " (:nome grupo)
                    " (ordem " (:ordem grupo) ") — "
                    (:descricao grupo)))
      (println (car/tabela-texto grupo))
      (println (str "Σ (dim ρi)² = " (car/soma-quadrados-dimensoes grupo)
                    " = |" (:nome grupo) "|"))
      0)
    (erro-grupo chave)))

(defn- comando-classes [chave]
  (if-let [grupo (grupo-ou-nil chave)]
    (do
      (println (str "Classes de conjugação de " (:nome grupo)
                    " (ordem " (:ordem grupo) "):"))
      (doseq [classe (:classes grupo)]
        (println (str "  " (:rotulo classe)
                      " (" (:tamanho classe) "): "
                      (clojure.string/join
                        ", " (map #(gr/nome-elemento grupo %)
                                  (:elementos classe))))))
      0)
    (erro-grupo chave)))

(defn- comando-carater [chave-grupo chave-rep]
  (let [grupo (grupo-ou-nil chave-grupo)]
    (cond
      (nil? grupo) (erro-grupo chave-grupo)
      (nil? (reps/representacao grupo chave-rep))
      (erro-representacao grupo chave-rep)
      :else
      (let [rep (reps/representacao grupo chave-rep)]
        (println (str "Caráter de " (:nome rep) " em " (:nome grupo)
                      " (dimensão " (:dimensao rep) "):"))
        (doseq [[classe valor] (map vector (:classes grupo)
                                    (car/carater grupo rep))]
          (println (str "  χ(" (:rotulo classe) ") = "
                        (alg/formatar-complexo valor)
                        "  (classe de tamanho " (:tamanho classe) ")")))
        (println (str "<χ, χ> = "
                      (alg/formatar-complexo
                        (car/produto-interno grupo rep rep))
                      (if (:irredutivel rep)
                        "  → irredutível"
                        "  → redutível")))
        0))))

(defn- comando-decompor [chave-grupo chave-rep]
  (let [grupo (grupo-ou-nil chave-grupo)]
    (cond
      (nil? grupo) (erro-grupo chave-grupo)
      (nil? (reps/representacao grupo chave-rep))
      (erro-representacao grupo chave-rep)
      :else
      (let [rep (reps/representacao grupo chave-rep)]
        (println (str (:nome rep) " de " (:nome grupo) " = "
                      (car/decomposicao-texto grupo rep)))
        (doseq [{:keys [irredutivel multiplicidade]}
                (car/multiplicidades grupo rep)]
          (println (str "  multiplicidade de " (:nome irredutivel)
                        ": " multiplicidade)))
        0))))

(defn- ler-porta [opcoes]
  (loop [opcoes opcoes
         porta 3430]
    (cond
      (empty? opcoes) {:porta porta}
      (= "--port" (first opcoes))
      (let [valor (second opcoes)
            numero (try (Integer/parseInt valor)
                        (catch Exception _ nil))]
        (if (and numero (< 0 numero 65536))
          (recur (drop 2 opcoes) numero)
          {:erro "--port espera um número de porta válido."}))
      :else {:erro (str "opção desconhecida para serve: "
                        (first opcoes))})))

(defn executar [argumentos]
  (let [[comando & resto] argumentos]
    (case comando
      ("--version" "-v" "versao") (do (println versao) 0)
      ("--help" "-h" "ajuda") (do (println (ajuda)) 0)
      "demo" (do (print (demo/demo-texto)) (flush) 0)
      "tabela" (if (= 1 (count resto))
                 (comando-tabela (first resto))
                 (erro-uso "o comando tabela espera um grupo."))
      "classes" (if (= 1 (count resto))
                  (comando-classes (first resto))
                  (erro-uso "o comando classes espera um grupo."))
      "carater" (if (= 2 (count resto))
                  (comando-carater (first resto) (second resto))
                  (erro-uso (str "o comando carater espera um grupo e "
                                 "uma representação.")))
      "decompor" (if (= 2 (count resto))
                   (comando-decompor (first resto) (second resto))
                   (erro-uso (str "o comando decompor espera um grupo e "
                                  "uma representação.")))
      "serve" (let [{:keys [porta erro]} (ler-porta resto)]
                (if erro
                  (erro-uso erro)
                  (do (web/servir porta) 0)))
      nil (erro-uso "nenhum comando informado.")
      (erro-uso (str "comando desconhecido: " comando)))))

(defn -main [& argumentos]
  (System/exit (executar (vec argumentos))))
