#!/usr/bin/env bash
# Confere as ferramentas do curso. Funciona no Git Bash (Windows) e no bash (Linux).
# Uso: bash scripts/verificar-ambiente.sh
set -u
falhas=0

linha() { printf '  %-8s %-9s %s\n' "$1" "$2" "$3"; }

verificar() {  # nome, comando, obrigatório (sim/não)
  local saida
  if saida=$(eval "$2" 2>&1 | head -n 1) && [ -n "$saida" ] && ! grep -qi "not found\|não encontrado" <<<"$saida"; then
    linha "[OK]" "$1" "$saida"
  elif [ "$3" = "sim" ]; then
    linha "[FALTA]" "$1" "obrigatório: consulte a Unidade 0"; falhas=$((falhas + 1))
  else
    linha "[--]" "$1" "opcional, não encontrado"
  fi
}

echo "StreamFlix: verificação do ambiente"
verificar "Git" "git --version" sim
# A JVM pode imprimir "Picked up ..." antes da versão; essas linhas são ignoradas.
versao_java() { java -version 2>&1 | grep -v '^Picked up' | head -n 1; }
verificar "Java" "versao_java" sim
if versao_java | grep -q '"25'; then
  linha "[OK]" "JDK 25" "versão exigida pelo projeto"
else
  linha "[AVISO]" "JDK 25" "o Gradle baixará o JDK 25 automaticamente (toolchain)"
fi
verificar "Gradle" "./gradlew --version -q 2>/dev/null | grep -m1 Gradle" sim
# O build compila o frontend do web-dashboard (npm install e ng build).
verificar "Node.js" "node --version" sim
verificar "Rover" "rover --version" não
verificar "Ollama" "ollama --version 2>&1 | grep -m1 -i 'version is'" não
verificar "VS Code" "code --version" não

if [ "$falhas" -eq 0 ]; then
  echo "Ambiente pronto para os laboratórios."
else
  echo "Itens obrigatórios ausentes: $falhas"
  exit 1
fi
