#!/usr/bin/env bash
# Cromo & Alma - build sem dependências externas (só o JDK). Equivale ao build.ps1.
# Uso:  bash build.sh            compila, testa e gera cromo-e-alma.jar
#       bash build.sh --so-testes  compila e testa, sem gerar o jar
#       bash build.sh --sem-testes compila e gera o jar sem rodar testes
set -euo pipefail
cd "$(dirname "$0")"

SO_TESTES=0
SEM_TESTES=0
for a in "$@"; do
  case "$a" in
    --so-testes) SO_TESTES=1 ;;
    --sem-testes) SEM_TESTES=1 ;;
  esac
done

case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=';' ;;
  *) SEP=':' ;;
esac

rm -rf out
mkdir -p out/classes out/test

echo "== Compilando"
find src/main/java -name '*.java' > out/fontes-main.txt
javac --release 21 -encoding UTF-8 -d out/classes @out/fontes-main.txt
cp -r src/main/resources/. out/classes/

echo "== Gerando capítulos do livro a partir dos catálogos"
java -cp out/classes cromo.regras.GeradorLivro out/classes/livro

if [ "$SEM_TESTES" -eq 0 ]; then
  echo "== Testes Java"
  find src/test/java -name '*.java' > out/fontes-test.txt
  javac --release 21 -encoding UTF-8 -cp out/classes -d out/test @out/fontes-test.txt
  java -Dfile.encoding=UTF-8 -cp "out/classes${SEP}out/test" cromo.TestesMain
  if command -v node >/dev/null 2>&1 && [ -d src/test/js ]; then
    echo "== Testes JS"
    for t in src/test/js/*.test.mjs; do node "$t"; done
  else
    echo "Aviso: node não encontrado, testes JS pulados."
  fi
fi

if [ "$SO_TESTES" -eq 0 ]; then
  echo "== Empacotando cromo-e-alma.jar"
  jar --create --file cromo-e-alma.jar --main-class cromo.Main -C out/classes .
  echo "Pronto: cromo-e-alma.jar"
fi
