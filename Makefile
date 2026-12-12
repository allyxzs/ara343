CLOJURE ?= clojure

.PHONY: test build demo serve clean

test:
	$(CLOJURE) -J-Dfile.encoding=UTF-8 -M:test

build:
	$(CLOJURE) -J-Dfile.encoding=UTF-8 -M -e "(require (quote ara343.main)) (println \"ARA 343: namespaces carregados sem erro.\")"

demo:
	./bin/ara343 demo

serve:
	./bin/ara343 serve

clean:
	rm -rf .cpcache target
