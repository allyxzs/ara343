# Changelog

## 1.0.0 — 2026-12-12

- Primeira versão do ARA 343 — Teoria das Representações em Clojure.
- Grupos finitos como permutações: S3, S4, V4, C4 e D4, com classes
  de conjugação calculadas.
- Representações matriciais concretas: trivial, sinal, padrão,
  bidimensional de S4, permutação, regular e as unidimensionais de
  V4, C4 (via raízes da unidade) e D4.
- Caracteres, tabelas de caracteres, ortogonalidade de linhas e
  colunas, produto interno e decomposição em irredutíveis.
- Critério de irredutibilidade `<χ, χ> = 1` e comutante da padrão de
  S3 (lema de Schur) resolvido por eliminação de Gauss.
- CLI em pt-BR (`demo`, `tabela`, `carater`, `decompor`, `classes`,
  `serve`) e servidor web próprio só em 127.0.0.1 (porta 3430).
- Zero dependências externas: só `clojure.core` e interop com o JDK.
