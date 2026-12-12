(ns ara343.web
  "Servidor HTTP próprio sobre java.net.ServerSocket, só em 127.0.0.1.

  Rotas:
    GET /                                        página HTML em pt-BR
    GET /api/tabela?grupo=s3                     tabela de caracteres
    GET /api/classes?grupo=s3                    classes de conjugação
    GET /api/decompor?grupo=s3&representacao=permutacao
    GET /api/grafico.svg                         tabela de S3 em SVG

  Contrato: parâmetro ausente ou inválido -> 400; rota desconhecida
  -> 404; método diferente de GET -> 405. JSON montado à mão
  (ara343.json), charset=utf-8 em todas as respostas."
  (:require [clojure.string]
            [ara343.algebra :as alg]
            [ara343.caracteres :as car]
            [ara343.grupos :as gr]
            [ara343.json :as json]
            [ara343.representacoes :as reps]
            [ara343.svg :as svg])
  (:import [java.net ServerSocket InetAddress URLDecoder]
           [java.io BufferedReader InputStreamReader]))

;; ------------------------------------------------------------------
;; Respostas JSON das rotas
;; ------------------------------------------------------------------

(defn- erro [mensagem]
  [400 "application/json; charset=utf-8"
   (json/codificar (array-map "erro" mensagem))])

(defn- json-ok [valor]
  [200 "application/json; charset=utf-8" (json/codificar valor)])

(defn- grupo-ou-erro [parametros]
  (let [chave (get parametros "grupo")]
    (cond
      (nil? chave) [nil (erro "Parâmetro 'grupo' é obrigatório.")]
      (nil? (gr/grupo chave))
      [nil (erro (str "Grupo desconhecido: " chave
                      ". Disponíveis: "
                      (clojure.string/join ", " (gr/nomes-grupos)) "."))]
      :else [(gr/grupo chave) nil])))

(defn- rota-tabela [parametros]
  (let [[grupo falha] (grupo-ou-erro parametros)]
    (if falha
      falha
      (let [{:keys [classes linhas]} (car/tabela grupo)]
        (json-ok
          (array-map
            "grupo" (:nome grupo)
            "ordem" (:ordem grupo)
            "classes" (mapv (fn [classe]
                              (array-map "rotulo" (:rotulo classe)
                                         "tamanho" (:tamanho classe)))
                            classes)
            "representacoes"
            (mapv (fn [{:keys [rep valores]}]
                    (array-map
                      "nome" (:nome rep)
                      "chave" (:chave rep)
                      "dimensao" (:dimensao rep)
                      "carater" (mapv json/complexo-json valores)))
                  linhas)
            "soma_quadrados_dimensoes"
            (car/soma-quadrados-dimensoes grupo)))))))

(defn- rota-classes [parametros]
  (let [[grupo falha] (grupo-ou-erro parametros)]
    (if falha
      falha
      (json-ok
        (array-map
          "grupo" (:nome grupo)
          "ordem" (:ordem grupo)
          "classes" (mapv (fn [classe]
                            (array-map
                              "rotulo" (:rotulo classe)
                              "tamanho" (:tamanho classe)
                              "elementos"
                              (mapv #(gr/nome-elemento grupo %)
                                    (:elementos classe))))
                          (:classes grupo)))))))

(defn- rota-decompor [parametros]
  (let [[grupo falha] (grupo-ou-erro parametros)
        chave-rep (get parametros "representacao")]
    (cond
      falha falha
      (nil? chave-rep)
      (erro "Parâmetro 'representacao' é obrigatório.")

      (nil? (reps/representacao grupo chave-rep))
      (erro (str "Representação desconhecida: " chave-rep
                 ". Disponíveis: "
                 (clojure.string/join
                   ", " (reps/nomes-representacoes grupo)) "."))

      :else
      (let [rep (reps/representacao grupo chave-rep)]
        (json-ok
          (array-map
            "grupo" (:nome grupo)
            "representacao" (:nome rep)
            "dimensao" (:dimensao rep)
            "carater" (mapv json/complexo-json (car/carater grupo rep))
            "decomposicao"
            (mapv (fn [{:keys [irredutivel multiplicidade]}]
                    (array-map "irredutivel" (:nome irredutivel)
                               "multiplicidade" multiplicidade))
                  (car/multiplicidades grupo rep))
            "texto" (car/decomposicao-texto grupo rep)))))))

(defn- pagina-inicial []
  (clojure.string/join
    "\n"
    ["<!DOCTYPE html>"
     "<html lang=\"pt-BR\">"
     "<head><meta charset=\"utf-8\">"
     "<title>ARA 343 — Teoria das Representações</title></head>"
     (str "<body style=\"font-family: monospace; background: #0d1117; "
          "color: #e6edf3; padding: 2em;\">")
     "<h1>ARA 343 — Teoria das Representações em Clojure</h1>"
     "<p><em>\"A simetria, em matrizes.\"</em></p>"
     (str "<p>Caracteres, tabelas, ortogonalidade e decomposição "
          "de representações de grupos finitos (S3, S4, V4, C4, D4).</p>")
     "<h2>API</h2>"
     "<ul>"
     "<li><a href=\"/api/tabela?grupo=s3\">/api/tabela?grupo=s3</a></li>"
     "<li><a href=\"/api/classes?grupo=s3\">/api/classes?grupo=s3</a></li>"
     (str "<li><a href=\"/api/decompor?grupo=s3&amp;representacao=permutacao\">"
          "/api/decompor?grupo=s3&amp;representacao=permutacao</a></li>")
     "<li><a href=\"/api/grafico.svg\">/api/grafico.svg</a></li>"
     "</ul>"
     "<img src=\"/api/grafico.svg\" alt=\"Tabela de caracteres de S3\">"
     "<p>Feito por allyxzs.</p>"
     "</body></html>"]))

;; ------------------------------------------------------------------
;; Roteamento e servidor
;; ------------------------------------------------------------------

(defn- analisar-alvo [alvo]
  (let [[caminho consulta] (clojure.string/split alvo #"\?" 2)
        parametros (if (clojure.string/blank? consulta)
                     {}
                     (into {}
                           (for [trecho (clojure.string/split consulta #"&")
                                 :when (not (clojure.string/blank? trecho))]
                             (let [[nome valor]
                                   (clojure.string/split trecho #"=" 2)]
                               [(URLDecoder/decode nome "UTF-8")
                                (URLDecoder/decode (or valor "") "UTF-8")]))))]
    [caminho parametros]))

(defn rotear [metodo alvo]
  (if (not= metodo "GET")
    [405 "application/json; charset=utf-8"
     (json/codificar (array-map "erro" "Método não permitido: use GET."))]
    (let [[caminho parametros] (analisar-alvo alvo)]
      (case caminho
        "/" [200 "text/html; charset=utf-8" (pagina-inicial)]
        "/api/tabela" (rota-tabela parametros)
        "/api/classes" (rota-classes parametros)
        "/api/decompor" (rota-decompor parametros)
        "/api/grafico.svg" [200 "image/svg+xml; charset=utf-8"
                            (svg/gerar-grafico-svg)]
        [404 "application/json; charset=utf-8"
         (json/codificar
           (array-map "erro" (str "Rota desconhecida: " caminho)))]))))

(def ^:private textos-status
  {200 "OK" 400 "Bad Request" 404 "Not Found" 405 "Method Not Allowed"})

(defn- atender [cliente]
  (try
    (let [leitor (BufferedReader.
                   (InputStreamReader. (.getInputStream cliente) "UTF-8"))
          linha (.readLine leitor)]
      ;; consome os cabeçalhos
      (loop []
        (let [cabecalho (.readLine leitor)]
          (when (and cabecalho (not (clojure.string/blank? cabecalho)))
            (recur))))
      (when linha
        (let [[metodo alvo] (clojure.string/split linha #" ")
              [codigo tipo corpo] (rotear metodo alvo)
              corpo-bytes (.getBytes corpo "UTF-8")
              cabecalho (str "HTTP/1.1 " codigo " "
                             (get textos-status codigo "Erro") "\r\n"
                             "Content-Type: " tipo "\r\n"
                             "Content-Length: " (alength corpo-bytes)
                             "\r\nConnection: close\r\n\r\n")
              saida (.getOutputStream cliente)]
          (.write saida (.getBytes cabecalho "UTF-8"))
          (.write saida corpo-bytes)
          (.flush saida))))
    (catch Exception _ nil)
    (finally
      (try (.close cliente) (catch Exception _ nil)))))

(defn servir
  "Sobe o servidor SOMENTE em 127.0.0.1 na porta dada (bloqueante)."
  [porta]
  (let [servidor (ServerSocket. porta 50
                                (InetAddress/getByName "127.0.0.1"))]
    (println (str "ARA 343 servindo em http://127.0.0.1:" porta
                  "/ (Ctrl+C para parar)"))
    (flush)
    (loop []
      (atender (.accept servidor))
      (recur))))
