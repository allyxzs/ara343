# ARA 343 — Teoria das Representações em Clojure

<p align="center">
  <img src="assets/logo.svg" alt="Logo do ARA 343" width="220">
</p>

> **"A simetria, em matrizes."**

Agente matemático de **teoria das representações de grupos finitos**,
escrito em **Clojure** com **zero dependências externas** — só
`clojure.core` e interop com o JDK (o servidor web é próprio, sobre
`java.net.ServerSocket`). Feito por **allyxzs**, parte da família ARA.

Uma representação de um grupo `G` é um jeito de fazer cada elemento
de `G` agir como uma matriz, respeitando a multiplicação do grupo:
`ρ(g·h) = ρ(g)·ρ(h)`. O ARA 343 constrói essas matrizes de verdade
para cinco grupos clássicos, calcula seus **caracteres**
(`χ(g) = traço(ρ(g))`), monta as **tabelas de caracteres**, confere
a **ortogonalidade** e **decompõe** representações em irredutíveis.

<p align="center">
  <img src="assets/print.png" alt="Demonstração do ARA 343 no terminal" width="820">
</p>

<p align="center">
  <img src="assets/demo.gif" alt="GIF da demonstração do ARA 343" width="820">
</p>

<p align="center">
  <img src="assets/grafico.svg" alt="Tabela de caracteres de S3" width="760">
</p>

## O que ele faz

- **Grupos como permutações**: S3 (ordem 6), S4 (ordem 24), V4
  (Klein, ordem 4), C4 (cíclico, ordem 4) e D4 (diedral, ordem 8),
  com **classes de conjugação calculadas** a partir da definição.
- **Representações matriciais concretas**: trivial, sinal, padrão
  de S3 (rotação de 120° e reflexão), padrão 3D de S4 (ação no
  hiperplano `x0+x1+x2+x3=0`), padrão ⊗ sinal, a **bidimensional**
  de S4 (via ação nos três emparelhamentos, compondo S4 → S3),
  permutação, regular, as unidimensionais de V4 e D4 e as de C4 via
  **raízes da unidade** (`1, i, -1, -i`).
- Várias representações são definidas **pelas imagens dos
  geradores** e estendidas ao grupo inteiro por busca em largura —
  se as matrizes não respeitarem as relações do grupo, a construção
  falha na hora.
- **Caracteres e tabelas** dos cinco grupos, com ortogonalidade das
  linhas (`<χi, χj> = δij`) e das colunas verificada numericamente.
- **Decomposição**: multiplicidades pelo produto interno de
  caracteres, `<χ, ψ> = (1/|G|) Σ χ(g)·conj(ψ(g))`.
- **Critério de irredutibilidade** `<χ, χ> = 1` e o **lema de
  Schur** na prática: o comutante da padrão de S3 (matrizes que
  comutam com toda a representação) tem dimensão 1 — só os múltiplos
  da identidade — resolvido por eliminação de Gauss própria.
- Números **complexos próprios** (pares `[re im]`) e álgebra linear
  pequena escrita à mão. JSON também montado à mão.

## Como rodar

Pré-requisitos: **JDK 17+** e as
[Clojure CLI tools](https://clojure.org/guides/install_clojure).
Na primeira execução, o jar do Clojure é baixado do Maven Central
(bootstrap único); depois disso tudo roda offline. Não há nenhuma
outra dependência.

```sh
git clone https://github.com/allyxzs/ara343.git
cd ara343
chmod +x bin/ara343   # o editor web do GitHub perde o bit executável
./bin/ara343 demo
```

O lançador usa o executável apontado pela variável `CLOJURE`, ou
`clojure` do `PATH`. O `Makefile` aceita o mesmo ajuste
(`make test CLOJURE=/caminho/para/clojure`).

## Comandos

```text
ara343 --version                        mostra a versão
ara343 demo                             demonstração completa
ara343 tabela <grupo>                   tabela de caracteres
ara343 carater <grupo> <representacao>  caráter nas classes
ara343 decompor <grupo> <representacao> decomposição em irredutíveis
ara343 classes <grupo>                  classes de conjugação
ara343 serve [--port 3430]              servidor web em 127.0.0.1
```

Grupos: `s3`, `s4`, `v4`, `c4`, `d4`. Representações de cada grupo:
as irredutíveis (`trivial`, `sinal`, `padrao`, `bidimensional`,
`padrao-sinal`, `chi1`… conforme o grupo) mais `permutacao` e
`regular`. Uso inválido imprime a ajuda em pt-BR e sai com código 1.

Exemplos:

```sh
./bin/ara343 tabela s4
./bin/ara343 carater s3 padrao
./bin/ara343 decompor s3 regular
./bin/ara343 classes d4
```

## Demonstração

Saída real de `./bin/ara343 demo`:

```text
ARA 343 — Teoria das Representações em Clojure
"A simetria, em matrizes."

== Tabela de caracteres de S3 (ordem 6) ==
classe            e (1)      (0 1) (3)   (0 1 2) (2)
trivial             1            1            1
sinal               1           -1            1
padrão              2            0           -1
linhas ortonormais <χi, χj> = δij: sim · colunas ortogonais: sim

== Decomposições em S3 ==
permutação = trivial + padrão
regular    = trivial + sinal + 2·padrão
Σ (dim ρi)² = 1² + 1² + 2² = 6 = |S3|

== Critério de irredutibilidade: <χ, χ> = 1 ==
<χ, χ> da padrão     = 1  → irredutível
<χ, χ> da permutação = 2  → redutível (duas componentes)
comutante da padrão: dimensão 1 (só múltiplos da identidade — lema de Schur)

== Tabela de caracteres de S4 (ordem 24) ==
classe             e (1)      (0 1) (6)  (0 1)(2 3) (3) (0 1 2) (8) (0 1 2 3) (6)
trivial              1            1            1            1            1
sinal                1           -1            1            1           -1
bidimensional        2            0            2           -1            0
padrão               3            1           -1            0           -1
padrão ⊗ sinal       3           -1           -1            0            1
regular de S4 = trivial + sinal + 2·bidimensional + 3·padrão + 3·padrão ⊗ sinal

== Outros grupos ==
V4 (ordem 4): irredutíveis de dimensões 1, 1, 1, 1; Σ dim² = 4
C4: caráter de χ₁ nas classes e, r, r², r³: 1, i, -1, -i
D4 (ordem 8): irredutíveis de dimensões 1, 1, 1, 1, 2; Σ dim² = 8
S4: Σ dim² = 24 = |S4|

Feito por allyxzs.
```

## A matemática, passo a passo

### 1. Representações e caracteres

Dado um grupo finito `G`, uma representação é um homomorfismo
`ρ: G → GL(V)`. O **caráter** `χ(g) = traço(ρ(g))` resume a
representação num número por elemento — e, como o traço é invariante
por conjugação, `χ` é constante nas **classes de conjugação**. É por
isso que a tabela de caracteres tem uma coluna por classe, e não por
elemento.

### 2. A tabela de S3

S3 tem três classes — identidade, transposições e 3-ciclos — logo
três irredutíveis. A trivial manda tudo em `1`; a sinal manda cada
permutação no seu sinal; a **padrão** (dimensão 2) faz `(0 1 2)` agir
como rotação de 120° e `(0 1)` como reflexão, com caracteres
`2, 0, -1`. Repare: `1² + 1² + 2² = 6 = |S3|` — a soma dos quadrados
das dimensões das irredutíveis é sempre a ordem do grupo.

### 3. Produto interno e decomposição

Com `<χ, ψ> = (1/|G|) Σ χ(g)·conj(ψ(g))`, as linhas da tabela são
**ortonormais**. Isso transforma decomposição em aritmética: a
multiplicidade da irredutível `ρi` dentro de `ρ` é `<χ, χi>`. Assim,
a representação de permutação de S3 (matrizes 3×3 que permutam os
vetores da base) se decompõe como **trivial + padrão**, e a regular
(o grupo agindo sobre si mesmo) como
**trivial + sinal + 2·padrão** — em geral, a regular contém cada
irredutível com multiplicidade igual à sua dimensão, o que os testes
conferem nos cinco grupos.

### 4. Irredutibilidade e o lema de Schur

Uma representação é irredutível se, e somente se, `<χ, χ> = 1`. A
padrão de S3 passa no teste (`<χ, χ> = 1`); a permutação não
(`<χ, χ> = 2`, duas componentes). Pelo **lema de Schur**, quem comuta
com uma irredutível são só os múltiplos da identidade: o ARA 343
monta o sistema linear `X·ρ(g) = ρ(g)·X` para os geradores da padrão
de S3 e resolve por eliminação de Gauss — o espaço de soluções tem
dimensão **1**, como manda o lema.

### 5. Os outros grupos

- **V4** (Klein) é abeliano: 4 classes unitárias, 4 irredutíveis de
  dimensão 1.
- **C4** também: seus caracteres usam raízes da unidade —
  `χ₁` vale `1, i, -1, -i` em `e, r, r², r³`.
- **D4** (simetrias do quadrado, ordem 8): dimensões `1, 1, 1, 1, 2`,
  com a padrão sendo a ação geométrica usual (rotação de 90° e
  reflexão).
- **S4** (ordem 24): dimensões `1, 1, 2, 3, 3`. A bidimensional vem
  da ação de S4 nos três emparelhamentos de `{0,1,2,3}`, que dá um
  homomorfismo S4 → S3; compondo com a padrão de S3, pronto.

## Servidor web

```sh
./bin/ara343 serve            # http://127.0.0.1:3430/
```

O servidor escuta **somente em 127.0.0.1**. Rotas:

| Rota | Descrição |
| --- | --- |
| `GET /` | página HTML em pt-BR |
| `GET /api/tabela?grupo=s3` | tabela de caracteres em JSON |
| `GET /api/classes?grupo=s3` | classes de conjugação |
| `GET /api/decompor?grupo=s3&representacao=permutacao` | decomposição |
| `GET /api/grafico.svg` | tabela de S3 como grade colorida |

Parâmetro ausente ou inválido → `400`; rota desconhecida → `404`;
método diferente de GET → `405`. JSON montado à mão, sempre com
`charset=utf-8`.

Exemplo real:

```sh
curl "http://127.0.0.1:3430/api/decompor?grupo=s3&representacao=permutacao"
```

```json
{"grupo": "S3", "representacao": "permutação", "dimensao": 3, "carater": [3, 1, 0], "decomposicao": [{"irredutivel": "trivial", "multiplicidade": 1}, {"irredutivel": "padrão", "multiplicidade": 1}], "texto": "trivial + padrão"}
```

## Estrutura do projeto

```text
ara343/
├── bin/ara343                  lançador (sh)
├── deps.edn                    só o Clojure, sem dependências externas
├── Makefile                    test / build / demo / serve / clean
├── src/ara343/
│   ├── algebra.clj             complexos [re im], matrizes, posto (Gauss)
│   ├── grupos.clj              permutações, S3/S4/V4/C4/D4, classes
│   ├── representacoes.clj      matrizes concretas de cada representação
│   ├── caracteres.clj          traços, produto interno, decomposição
│   ├── json.clj                JSON montado à mão
│   ├── svg.clj                 grafico.svg gerado pelo próprio código
│   ├── demo.clj                demonstração determinística
│   ├── web.clj                 servidor HTTP próprio (127.0.0.1)
│   └── main.clj                CLI em pt-BR
├── tests/test_ara343.clj       harness próprio, sem framework externo
├── tools/
│   ├── gerar_svg.clj           regenera assets/grafico.svg
│   └── make_gifs.py            gera demo.gif/print.png (PIL)
└── assets/                     logo.svg, grafico.svg, demo.gif, print.png
```

## Testes

```sh
make test
```

138 verificações: álgebra de complexos e matrizes, ordens e classes
dos grupos, **homomorfismo** de cada representação (todos os pares de
elementos), as cinco tabelas de caracteres valor a valor,
ortogonalidade de linhas e colunas, `Σ dim² = |G|`, decomposições
(inclusive a regular de todos os grupos), `<χ, χ>` da padrão e da
permutação, dimensão do comutante, JSON, SVG byte a byte e demo
determinístico. O CI (GitHub Actions) instala JDK 17 e as Clojure
tools, roda os testes, o build, `--version`, o demo e confere que o
`grafico.svg` regenerado é idêntico ao commitado.

## Licença

MIT — veja [LICENSE](LICENSE). Feito por **allyxzs**.
