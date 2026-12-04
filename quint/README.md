# Quint specifications

This folder holds an executable [Quint](https://quint-lang.org) specification for each data structure in `src/main/scala`. Each spec models the representation that the Scala code uses, and checks it against a simple abstract specification.

## Run the checks

Install Quint 0.35 or later, then run:

```sh
quint/check.sh
```

`sbt quintCheck` runs the same script, and `sbt commitCheck` runs that task. The script does these steps:

1. It typechecks every spec and every test file.
2. It runs the scenario tests (`quint test`).
3. It simulates each spec (`quint run`). Quint checks every `invariant` definition of the spec after every step, and counts the traces that reach each `observation` definition. An observation that is reached in 0 traces fails the run, because it shows an action that never fires. The run fails too when no invariant is checked or no observation is counted.
4. It simulates the buffer without its lock, and expects a violation.

`STEPS` (default 30) and `SAMPLES` (default 10000) change the length and the number of traces.

The checks are sampled simulations, not exhaustive model checking. A pass means that 10000 random traces found no violation.

## Replay against the Scala code

The specs are hand translations of the Scala code. The checks above show that each spec is consistent, but not that it agrees with the code. For Queue and HashMap, two Scala suites check that agreement:

```mermaid
flowchart LR
  S[Queue.qnt<br/>HashMap.qnt] -- "quint run --mbt --out-itf" --> T[ITF traces<br/>src/test/resources/quint-traces]
  T --> R[QueueTraceSuite<br/>HashMapTraceSuite]
  C[Queue.scala<br/>HashMap.scala] --> R
```

1. `quint/generate-traces.sh` writes 20 random traces of 40 steps for each spec, in the Informal Trace Format (ITF). The `--mbt` option records the action and its arguments for each step. The seed is fixed, so the same spec gives the same traces. Quint checks every invariant while it writes the traces, so a spec that breaks an invariant gives no traces.
2. `QueueTraceSuite` and `HashMapTraceSuite` replay each trace on the real class. After each step, they compare the return value and the private fields (read by reflection) with the state of the spec. `HashMapTraceSuite` also compares `get`, `keySet` and `size` with the abstract map.

The traces are committed, so the Scala tests need no Quint install.

Two sbt tasks run these steps. Both need `quint` and `jq`:

- `sbt quintTraces` runs `quint/generate-traces.sh`.
- `sbt quintTraceTest` runs `quintTraces`, then the `*TraceSuite` tests on the new traces.

`sbt commitCheck` runs `quintCheck` and `quintTraceTest`, so it also needs `quint` and `jq`. The CI workflow runs only `testFull`, which replays the committed traces.

The replay finds faults that the existing suites miss. With `entries > capacity * loadFactor` in place of `>=` in `HashMap.rebalance`, `HashMapSuite` passes, but all 20 HashMap replays fail.

The other specs are not replayed yet. For ThreadSafeCircularBuffer, a replay can only check calls in sequence, because a test cannot control the thread interleaving on the JVM.

## How each spec is built

Each action changes two things: the implementation state, which mirrors the Scala fields, and an abstract specification of the same data. The `invariant` definitions then compare the two, and the `observation` definitions name the states that the traces must reach: one for each action, and one for each edge state.

```mermaid
flowchart LR
  A[Action: one Scala method call] --> I[Implementation state<br/>mirrors the Scala fields]
  A --> S[Abstract specification<br/>list, map or call history]
  I --> V{Invariants}
  S --> V
  I --> R[Representation invariants<br/>for example the probe chains]
  R --> V
```

Quint has no recursive types and no recursion. The specs use these replacements:

- A linked list is a Quint `List`, head first.
- A tree is a map from a path (a list of `L` and `R` turns) to a node.
- A recursive method is a bounded fold. `Tree.bottomUp` visits the deepest level first, so the results for the children exist before their parent needs them.

## Source-file correspondence

| Spec | Scala source | Abstract specification | Main invariants |
|---|---|---|---|
| `Queue.qnt` | `Queue.scala` | Call history (`enqueued`, `dequeued`) | `ringConsistent`, `fifo` |
| `ThreadSafeCircularBuffer.qnt` | `ThreadSafeCircularBuffer.scala` | Call history | `mutualExclusion`, `ringConsistent`, `fifo` |
| `LinkedList.qnt` | `LinkedList.scala` | Quint list built-ins | `sizeIsLength`, `iteratorYieldsHeadToTail`, `foldLeftIsLeftToRight` |
| `Stack.qnt` | `Stack.scala` (uses `LinkedList.scala`) | List in push order | `abstraction`, `popReturnsLastPushed`, `peekIsTop` |
| `Vector.qnt` | `Vector.scala` | List | `abstraction`, `capacityBound`, `getAgrees` |
| `HashMap.qnt` | `HashMap.scala` | Map from key to value | `probeChainsUnbroken`, `loadFactorBound`, `abstraction`, `getAgrees`, `resultsAgree` |
| `Tree.qnt` | `Tree.scala` | Traversal orders defined from the paths | `isFullBinaryTree`, `inOrderAgrees`, `preOrderAgrees`, `postOrderAgrees` |
| `BST.qnt` | `BST.scala` | Map from key to value | `searchTreeOrder`, `abstraction`, `searchAgrees` |

Each spec has a `*_test.qnt` file with scenario tests that follow the matching Scala suite in `src/test/scala`.

## The thread-safe buffer

`ThreadSafeCircularBuffer.qnt` splits each method into its statements, so the statements of different threads can interleave. The monitor lock is explicit. Each thread follows these steps:

```mermaid
stateDiagram-v2
  [*] --> Idle
  Idle --> EnqWrite: startEnqueue (take lock, buffer not full)
  EnqWrite --> EnqAdvance: buffer(rear) = item
  EnqAdvance --> EnqCount: rear = (rear + 1) % capacity
  EnqCount --> Idle: currentSize += 1 (release lock)
  Idle --> DeqRead: startDequeue (take lock, buffer not empty)
  DeqRead --> DeqClear: item = buffer(front)
  DeqClear --> DeqAdvance: buffer(front) = null
  DeqAdvance --> DeqCount: front = (front + 1) % capacity
  DeqCount --> Idle: currentSize -= 1 (release lock)
```

There are two instances:

- `ThreadSafeCircularBufferLocked` models the real code. No violation is found.
- `ThreadSafeCircularBufferUnlocked` removes the lock. The simulation finds a lost value: two threads write to the same slot before either thread advances `rear`. `lostValueWithoutLockTest` in the test file shows this trace step by step.

## What the specs do not cover

- `Strips.scala`. It is a planner, not a data structure.
- Calls that fail without a change of state: enqueue on a full queue or buffer, and dequeue on an empty one. The actions are disabled in those states, and the scenario tests check that.
- Exceptions: the constructor checks (`require`, `assert`), `next()` on an exhausted iterator, null keys in `HashMap`, and the single-use behaviour of iterators.
- Generic element types. All values are `int`.
- The `HashMap` hash function. The keys are small non-negative ints, for which `index(k)` is `k % capacity`. Key 0 and key 8 collide at capacity 8, for example.
- The float load factor. The spec uses the fraction `LOAD_FACTOR_NUM / LOAD_FACTOR_DEN`.
- A resize that starts a second resize in `HashMap`. The model re-inserts without the recursive call to `rebalance`. That is exact when `LOAD_FACTOR_DEN <= INITIAL_CAPACITY * LOAD_FACTOR_NUM`, and `noNestedResizeTest` checks this for the configured instance.
- Structural sharing in `LL`, `BST` and `Vector`. The specs use value semantics, so an old version cannot change.
- A `Vector` constructor array longer than `MAX_INITIAL_ARRAY` (3). `capacityBound` assumes that the first backing array has at most 8 slots.
- The Java memory model. The buffer spec assumes that each statement is atomic and that every thread sees each write at once. Without the lock, the real JVM can show more races, not fewer.
- Performance, such as the cost of copying in `Vector.append`.

## When to update the specs

The spec is the reference for what the code must do.

1. Before you change a Scala file in the table above, change the matching spec.
2. Run `quint/check.sh` to check the spec.
3. Change the Scala code, and run `sbt commitCheck`. It checks the specs, writes the traces again and runs all the Scala tests.
4. Commit the spec, the traces and the code together.

Do not change a spec to agree with code that is wrong. If a spec seems wrong, find out why before you change it.
