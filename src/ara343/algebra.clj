(ns ara343.algebra
  "Álgebra linear pequena e números complexos próprios.

  Complexos são pares [re im] de doubles. Matrizes são vetores de
  vetores (linhas) de complexos. Zero dependências: só clojure.core."
  (:require [clojure.string]))

;; ------------------------------------------------------------------
;; Números complexos como pares [re im]
;; ------------------------------------------------------------------

(def zero-c [0.0 0.0])
(def um-c [1.0 0.0])
(def i-c [0.0 1.0])

(defn c
  "Cria um complexo a partir da parte real (e imaginária opcional)."
  ([re] [(double re) 0.0])
  ([re im] [(double re) (double im)]))

(defn c+ [[a b] [d e]] [(+ a d) (+ b e)])
(defn c- [[a b] [d e]] [(- a d) (- b e)])
(defn c* [[a b] [d e]] [(- (* a d) (* b e)) (+ (* a e) (* b d))])
(defn c-conj [[a b]] [a (- b)])
(defn c-escala [k [a b]] [(* k a) (* k b)])
(defn c-abs2 [[a b]] (+ (* a a) (* b b)))

(defn c-potencia-i
  "i^k exato, para k inteiro qualquer (usado nos caracteres de C_n)."
  [k]
  (case (mod k 4)
    0 [1.0 0.0]
    1 [0.0 1.0]
    2 [-1.0 0.0]
    3 [0.0 -1.0]))

(defn perto?
  "Dois complexos estão a menos de tol um do outro?"
  ([x y] (perto? x y 1.0e-9))
  ([x y tol] (< (c-abs2 (c- x y)) (* tol tol))))

(defn inteiro-proximo
  "Se o complexo é (quase) um inteiro real, devolve esse inteiro;
  caso contrário, nil."
  [x]
  (let [[re im] x
        n (Math/round re)]
    (when (and (< (Math/abs im) 1.0e-9)
               (< (Math/abs (- re n)) 1.0e-9))
      n)))

(defn formatar-numero
  "Formata um double sem zeros à toa: 2.0 -> \"2\", 0.5 -> \"0.5\"."
  [x]
  (let [n (Math/round (double x))]
    (if (< (Math/abs (- x n)) 1.0e-9)
      (str n)
      (let [s (String/format java.util.Locale/US "%.6f"
                             (object-array [(double x)]))]
        (-> s
            (clojure.string/replace #"0+$" "")
            (clojure.string/replace #"\.$" ""))))))

(defn formatar-complexo
  "Formata um complexo de forma legível: 1, -1, i, -i, 2+3i, 0.5-0.866i."
  [[re im]]
  (cond
    (< (Math/abs im) 1.0e-9) (formatar-numero re)
    (< (Math/abs re) 1.0e-9) (cond
                               (< (Math/abs (- im 1.0)) 1.0e-9) "i"
                               (< (Math/abs (+ im 1.0)) 1.0e-9) "-i"
                               :else (str (formatar-numero im) "i"))
    :else (str (formatar-numero re)
               (if (neg? im) "-" "+")
               (let [a (Math/abs im)]
                 (if (< (Math/abs (- a 1.0)) 1.0e-9)
                   "i"
                   (str (formatar-numero a) "i"))))))

;; ------------------------------------------------------------------
;; Matrizes (vetores de linhas de complexos)
;; ------------------------------------------------------------------

(defn matriz-real
  "Converte uma matriz de números reais para matriz de complexos."
  [linhas]
  (mapv (fn [linha] (mapv c linha)) linhas))

(defn identidade [n]
  (mapv (fn [i] (mapv (fn [j] (if (= i j) um-c zero-c)) (range n)))
        (range n)))

(defn dimensoes [m] [(count m) (count (first m))])

(defn transposta [m]
  (apply mapv vector m))

(defn m*
  "Multiplicação de matrizes."
  [a b]
  (let [bt (transposta b)]
    (mapv (fn [linha]
            (mapv (fn [coluna]
                    (reduce c+ zero-c (map c* linha coluna)))
                  bt))
          a)))

(defn m+
  [a b]
  (mapv (fn [la lb] (mapv c+ la lb)) a b))

(defn m-escala [k m]
  (mapv (fn [linha] (mapv #(c-escala k %) linha)) m))

(defn traco
  "Traço de uma matriz quadrada (soma da diagonal)."
  [m]
  (reduce c+ zero-c (map (fn [i] (get-in m [i i])) (range (count m)))))

(defn matriz-perto?
  ([a b] (matriz-perto? a b 1.0e-9))
  ([a b tol]
   (and (= (dimensoes a) (dimensoes b))
        (every? true?
                (map (fn [la lb]
                       (every? true? (map #(perto? %1 %2 tol) la lb)))
                     a b)))))

;; ------------------------------------------------------------------
;; Posto de uma matriz real (eliminação de Gauss com pivô parcial)
;; ------------------------------------------------------------------

(defn posto
  "Posto de uma matriz de doubles (vetores de vetores de números)."
  [matriz]
  (let [linhas (mapv (fn [l] (mapv double l)) matriz)
        n-linhas (count linhas)
        n-colunas (if (pos? n-linhas) (count (first linhas)) 0)]
    (loop [m linhas
           linha 0
           coluna 0
           r 0]
      (if (or (>= linha n-linhas) (>= coluna n-colunas))
        r
        (let [pivo (apply max-key
                          (fn [i] (Math/abs (get-in m [i coluna])))
                          (range linha n-linhas))]
          (if (< (Math/abs (get-in m [pivo coluna])) 1.0e-10)
            (recur m linha (inc coluna) r)
            (let [m (if (= pivo linha)
                      m
                      (assoc m linha (nth m pivo) pivo (nth m linha)))
                  valor-pivo (get-in m [linha coluna])
                  m (reduce (fn [m i]
                              (if (= i linha)
                                m
                                (let [fator (/ (get-in m [i coluna])
                                               valor-pivo)]
                                  (if (zero? fator)
                                    m
                                    (assoc m i
                                           (mapv (fn [x y]
                                                   (- x (* fator y)))
                                                 (nth m i)
                                                 (nth m linha)))))))
                            m
                            (range n-linhas))]
              (recur m (inc linha) (inc coluna) (inc r)))))))))
