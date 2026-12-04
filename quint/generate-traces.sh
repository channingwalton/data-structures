#!/usr/bin/env bash
# Writes the Quint traces that the Scala trace-replay suites read
# (QueueTraceSuite and HashMapTraceSuite).
#
# Run it after a change to Queue.qnt or HashMap.qnt, then run the Scala tests
# and commit the new traces. The seed is fixed, so the same spec gives the
# same traces. Quint checks every invariant of the instance while it writes
# the traces, so a spec that breaks an invariant gives no traces.
set -euo pipefail
cd "$(dirname "$0")"

OUT=../src/test/resources/quint-traces
TRACES=${TRACES:-20}
STEPS=${STEPS:-40}

# generate FILE MODULE FOLDER
generate() {
  local file=$1 main=$2 dir="$OUT/$3" output
  rm -rf "$dir"
  mkdir -p "$dir"
  output=$(quint run "$file" --main="$main" --mbt --seed=1 \
    --max-steps="$STEPS" --max-samples="$TRACES" --n-traces="$TRACES" \
    --out-itf="$dir/trace_{seq}.itf.json" 2>&1) || { echo "$output"; exit 1; }
  # Remove the creation time, so that the files change only when the traces do.
  for f in "$dir"/*.itf.json; do
    jq -c 'del(."#meta".description, ."#meta".timestamp)' "$f" >"$f.tmp"
    mv "$f.tmp" "$f"
  done
  echo "Wrote $(find "$dir" -name '*.itf.json' | wc -l | tr -d ' ') traces to $dir"
}

generate Queue.qnt QueueCap3 queue
generate HashMap.qnt HashMapSmall hashmap
