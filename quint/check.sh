#!/usr/bin/env bash
# Typechecks, tests and simulates every Quint spec in this folder.
#
# Each spec declares its properties as `invariant` and `observation`
# definitions. `quint run` checks every invariant of the instance after every
# step, and counts the traces that reach each observation. A simulation fails
# when an invariant is violated, when no invariant is checked, when no
# observation is counted, or when an observation is reached in 0 traces (an
# action that never fires).
# Set STEPS or SAMPLES to change the length or the number of traces.
#
# `sbt quintCheck` runs this script, and `sbt commitCheck` runs that task.
set -euo pipefail
cd "$(dirname "$0")"

STEPS=${STEPS:-30}
SAMPLES=${SAMPLES:-10000}

# simulate FILE MODULE
simulate() {
  local file=$1 main=$2 output
  echo "== simulate $main"
  output=$(quint run "$file" --main="$main" --max-steps="$STEPS" --max-samples="$SAMPLES" \
    2>&1) || { echo "$output"; exit 1; }
  echo "$output" | grep -E '^\[ok\]|^\[warning\]|^Checked invariants|observed'
  if ! echo "$output" | grep -q '^Checked invariants:'; then
    echo "No invariant was checked."
    exit 1
  fi
  if ! echo "$output" | grep -q 'was observed in'; then
    echo "No observation was counted."
    exit 1
  fi
  if echo "$output" | grep -q 'observed in 0 trace'; then
    echo "An observation was not reached."
    exit 1
  fi
}

for spec in Queue ThreadSafeCircularBuffer LinkedList Stack Vector HashMap Tree BST; do
  echo "== typecheck $spec"
  quint typecheck "$spec.qnt"
  quint typecheck "${spec}_test.qnt"
done

for test in Queue LinkedList Stack Vector HashMap Tree BST; do
  echo "== test $test"
  quint test "${test}_test.qnt"
done
echo "== test ThreadSafeCircularBuffer"
quint test ThreadSafeCircularBuffer_test.qnt --main=ThreadSafeCircularBuffer_test
quint test ThreadSafeCircularBuffer_test.qnt --main=ThreadSafeCircularBufferRace_test

simulate Queue.qnt QueueCap3

simulate ThreadSafeCircularBuffer.qnt ThreadSafeCircularBufferLocked

simulate LinkedList.qnt LinkedListSmall

simulate Stack.qnt StackSmall

simulate Vector.qnt VectorSmall

simulate HashMap.qnt HashMapSmall

simulate Tree.qnt TreeSmall

simulate BST.qnt BSTSmall

# The counterexample demo: without the lock, the simulation must find a violation
# of the invariants that it names.
echo "== simulate ThreadSafeCircularBufferUnlocked (expect a violation)"
if quint run ThreadSafeCircularBuffer.qnt --main=ThreadSafeCircularBufferUnlocked \
  --max-steps="$STEPS" --max-samples="$SAMPLES" --invariants ringConsistent fifo >/dev/null 2>&1; then
  echo "Expected a violation without the lock, but found none."
  exit 1
fi
echo "[ok] Violation found, as expected."

echo "All Quint checks passed."
