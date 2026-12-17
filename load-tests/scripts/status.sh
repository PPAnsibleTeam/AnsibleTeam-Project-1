#!/usr/bin/env bash
set -euo pipefail
result=${1:?Usage: load-tests/scripts/status.sh RESULTS_DIR}
if [[ ! -d "$result" ]]; then echo "Results directory not found: $result" >&2; exit 2; fi
if [[ ! -f "$result/selection.txt" ]]; then
  echo 'Замеры ещё не начались: подбор частот (pilot) не завершён.' >&2
  exit 2
fi
IFS=, read -r -a rates <<< "$(sed -n 's/^rates=//p' "$result/selection.txt")"
if [[ "${#rates[@]}" != 3 ]]; then echo 'Rate selection is not ready yet.' >&2; exit 2; fi
done_count=0
for rate in "${rates[@]}"; do
  for repeat in 1 2 3; do
    for mode in REPLICA MASTER; do
      dir="$result/rate-$rate/$mode-$repeat"
      if [[ -f "$dir/k6-exit-code.txt" && "$(cat "$dir/k6-exit-code.txt")" == 0 && -s "$dir/summary.json" && -s "$dir/samples.csv" ]]; then
        done_count=$((done_count + 1))
      fi
    done
  done
done
printf 'Измеряемых прогонов: %s/18\n' "$done_count"
if [[ -s "$result/comparison.csv" && -s "$result/analysis.log" ]]; then
  echo 'Анализ завершён.'
else
  echo 'Анализ ещё не завершён.'
fi
