(ns ara343.json
  "JSON montado à mão (zero dependências).

  Suporta mapas (chaves string ou keyword), vetores/listas, strings,
  números, booleanos e nil."
  (:require [clojure.string]))

(defn escapar-texto [s]
  (str "\""
       (-> s
           (clojure.string/replace "\\" "\\\\")
           (clojure.string/replace "\"" "\\\"")
           (clojure.string/replace "\n" "\\n")
           (clojure.string/replace "\r" "\\r")
           (clojure.string/replace "\t" "\\t"))
       "\""))

(defn numero-json
  "Inteiros sem casa decimal; doubles com até 6 casas, sem zeros à toa."
  [x]
  (cond
    (integer? x) (str x)
    (== x (Math/round (double x))) (str (Math/round (double x)))
    :else (let [s (String/format java.util.Locale/US "%.6f"
                                 (object-array [(double x)]))]
            (-> s
                (clojure.string/replace #"0+$" "")
                (clojure.string/replace #"\.$" "")))))

(defn codificar [valor]
  (cond
    (nil? valor) "null"
    (boolean? valor) (str valor)
    (string? valor) (escapar-texto valor)
    (keyword? valor) (escapar-texto (name valor))
    (number? valor) (numero-json valor)
    (map? valor) (str "{"
                      (clojure.string/join
                        ", "
                        (map (fn [[k v]]
                               (str (escapar-texto (if (keyword? k)
                                                     (name k)
                                                     (str k)))
                                    ": " (codificar v)))
                             valor))
                      "}")
    (sequential? valor) (str "["
                             (clojure.string/join
                               ", " (map codificar valor))
                             "]")
    :else (escapar-texto (str valor))))

(defn complexo-json
  "Complexo [re im] como número JSON se for (quase) real, senão como
  objeto {\"re\": ..., \"im\": ...}."
  [[re im]]
  (if (< (Math/abs im) 1.0e-9)
    re
    (array-map "re" re "im" im)))
