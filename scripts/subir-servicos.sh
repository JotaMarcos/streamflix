#!/usr/bin/env bash
# Sobe ratings-grpc, catalog-dgs e reviews-dgs em segundo plano, com logs em logs/.
# Uso: bash scripts/subir-servicos.sh   (para encerrar: bash scripts/parar-servicos.sh)
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
servicos=(ratings-grpc catalog-dgs reviews-dgs)

echo "Empacotando os serviços..."
./gradlew -q $(printf ':%s:bootJar ' "${servicos[@]}")

: > .pids
for s in "${servicos[@]}"; do
  java -jar "$s/build/libs/$s-1.0.0.jar" > "logs/$s.log" 2>&1 &
  echo $! >> .pids
  printf 'Iniciando %-13s (PID %s)\n' "$s" "$!"
done

for s in "${servicos[@]}"; do
  for _ in $(seq 1 240); do
    if grep -q "Started" "logs/$s.log"; then
      printf '  %-13s %s\n' "$s" "$(grep -o 'Started [A-Za-z]* in [0-9.]* seconds' "logs/$s.log")"
      continue 2
    fi
    sleep 0.5
  done
  echo "  $s não subiu em 120 s; veja logs/$s.log"; exit 1
done
echo "Pronto: catalog-dgs :8081 | reviews-dgs :8082 | ratings-grpc :9090"
