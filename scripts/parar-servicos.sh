#!/usr/bin/env bash
# Encerra os serviços iniciados por subir-servicos.sh.
cd "$(dirname "$0")/.."
[ -f .pids ] || { echo "Nenhum serviço registrado em .pids"; exit 0; }
while read -r pid; do
  kill "$pid" 2>/dev/null && echo "Encerrado PID $pid"
done < .pids
rm -f .pids
