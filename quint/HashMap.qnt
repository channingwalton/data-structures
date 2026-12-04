// -*- mode: Bluespec; -*-
/**
 * Mutable hash map with open addressing and linear probing.
 *
 * Source: src/main/scala/HashMap.scala
 *
 * The state mirrors the Scala fields. The two arrays `keys` and `values` are
 * one list of slots, and `capacity` and `entries` are as in the code. The
 * `rehashing` flag is only true inside `remove`, so it is a parameter of the
 * internal put, not state.
 *
 * The abstract specification is a separate map from key to value. Each put
 * and remove records the result from the implementation and the result from
 * the map, and an invariant says that they agree.
 *
 * Abstractions:
 * - Keys are small non-negative ints. For 0 <= k < 65536, `k.##` is k and
 *   `hash ^ (hash >>> 16)` is k, so `index(k)` is `k % capacity`.
 * - The load factor is the fraction LOAD_FACTOR_NUM / LOAD_FACTOR_DEN,
 *   because Quint has no floats.
 * - `rebalance` calls `put`, and `put` can call `rebalance` again. Quint has
 *   no recursion, so the model re-inserts with the internal put that does not
 *   resize. This is exact when LOAD_FACTOR_DEN <= INITIAL_CAPACITY *
 *   LOAD_FACTOR_NUM: then a resize never starts a second resize (see the
 *   assumption test in HashMap_test.qnt).
 * - `put` throws IllegalStateException when the probe finds no free slot. The
 *   model leaves the table unchanged in that case, so the `abstraction`
 *   invariant fails if it ever happens.
 */
module HashMap {
  type Option[a] = Some(a) | None

  const KEYS: Set[int]
  const VALUES: Set[int]
  const INITIAL_CAPACITY: int
  const LOAD_FACTOR_NUM: int
  const LOAD_FACTOR_DEN: int

  type Entry = { key: int, value: int }

  /// One slot of the two arrays. `Free` is `keys(pos) == null`.
  type Slot = Free | Used(Entry)

  type Table = { capacity: int, slots: List[Slot], entries: int }

  /// The results of the most recent call, from the implementation and from the map.
  type Call =
    | NoCall
    | PutCall({ key: int, impl: Option[int], spec: Option[int] })
    | RemoveCall({ key: int, impl: Option[int], spec: Option[int], reinserted: int })

  var table: Table
  /// The abstract map.
  var model: int -> int
  var lastCall: Call

  // ---------------------------------------------------------------- functional layer

  pure def freeSlots(n: int): List[Slot] = range(0, n).foldl(List(), (acc, _) => acc.append(Free))

  pure def emptyTable(capacity: int): Table =
    { capacity: capacity, slots: freeSlots(capacity), entries: 0 }

  /// `(h & 0x7fffffff) % capacity`, where h is k for the small keys of the model.
  pure def index(k: int, capacity: int): int = k % capacity

  /// The probe loop stops at a free slot or at the slot with key k.
  pure def stopsAt(s: Slot, k: int): bool =
    match s {
      | Free => true
      | Used(e) => e.key == k
    }

  /// `probe`: the position of key k or of the first free slot after its home
  /// slot. -1 if the loop gets back to the start.
  pure def probe(t: Table, k: int): int = {
    val start = index(k, t.capacity)
    range(0, t.capacity).foldl(-1, (found, i) =>
      if (found != -1) found
      else {
        val pos = (start + i) % t.capacity
        if (stopsAt(t.slots[pos], k)) pos else -1
      })
  }

  pure def valueAt(t: Table, pos: int): Option[int] =
    if (pos == -1) None
    else match t.slots[pos] {
      | Free => None
      | Used(e) => Some(e.value)
    }

  pure def implGet(t: Table, k: int): Option[int] = valueAt(t, probe(t, k))

  /// `put` without the call to `rebalance`. `inserted` is true when the key is new.
  pure def putNoResize(t: Table, k: int, v: int): { table: Table, old: Option[int], inserted: bool } = {
    val pos = probe(t, k)
    if (pos == -1) { table: t, old: None, inserted: false } // the Scala code throws here
    else {
      val written = { ...t, slots: t.slots.replaceAt(pos, Used({ key: k, value: v })) }
      match t.slots[pos] {
        | Used(e) => { table: written, old: Some(e.value), inserted: false }
        | Free => { table: { ...written, entries: t.entries + 1 }, old: None, inserted: true }
      }
    }
  }

  /// `entries >= capacity * loadFactor`
  pure def needsResize(t: Table): bool =
    t.entries * LOAD_FACTOR_DEN >= t.capacity * LOAD_FACTOR_NUM

  /// The body of `rebalance`: double the capacity and re-insert every entry in slot order.
  pure def resize(t: Table): Table =
    range(0, t.capacity).foldl(emptyTable(t.capacity * 2), (acc, i) =>
      match t.slots[i] {
        | Free => acc
        | Used(e) => putNoResize(acc, e.key, e.value).table
      })

  /// `put(k, v)` from a client, where `rehashing` is false.
  pure def implPut(t: Table, k: int, v: int): { table: Table, old: Option[int] } = {
    val r = putNoResize(t, k, v)
    { table: if (r.inserted and needsResize(r.table)) resize(r.table) else r.table, old: r.old }
  }

  /// `rehashCluster(removedPos)`: take out every entry after the removed slot,
  /// up to the next free slot, then put each one back with `rehashing` true.
  pure def rehashCluster(t: Table, removedPos: int): { table: Table, reinserted: int } = {
    val scan = range(1, t.capacity).foldl({ table: t, toReinsert: List(), stopped: false }, (s, i) =>
      if (s.stopped) s
      else {
        val pos = (removedPos + i) % t.capacity
        match s.table.slots[pos] {
          | Free => { ...s, stopped: true }
          | Used(e) => {
              table: { ...s.table, slots: s.table.slots.replaceAt(pos, Free), entries: s.table.entries - 1 },
              toReinsert: s.toReinsert.append(e),
              stopped: false,
            }
        }
      })
    {
      table: scan.toReinsert.foldl(scan.table, (acc, e) => putNoResize(acc, e.key, e.value).table),
      reinserted: scan.toReinsert.length(),
    }
  }

  pure def implRemove(t: Table, k: int): { table: Table, old: Option[int], reinserted: int } = {
    val pos = probe(t, k)
    val old = valueAt(t, pos)
    match old {
      | None => { table: t, old: None, reinserted: 0 }
      | Some(_) => {
          val cleared = { ...t, slots: t.slots.replaceAt(pos, Free), entries: t.entries - 1 }
          val r = rehashCluster(cleared, pos)
          { table: r.table, old: old, reinserted: r.reinserted }
        }
    }
  }

  pure def usedEntries(t: Table): List[Entry] =
    t.slots.foldl(List(), (acc, s) =>
      match s {
        | Free => acc
        | Used(e) => acc.append(e)
      })

  /// `keySet`
  pure def implKeySet(t: Table): Set[int] =
    usedEntries(t).foldl(Set(), (acc, e) => acc.union(Set(e.key)))

  /// The pairs that `iterator` yields, in slot order.
  pure def implIterator(t: Table): List[(int, int)] =
    usedEntries(t).foldl(List(), (acc, e) => acc.append((e.key, e.value)))

  pure def specGet(m: int -> int, k: int): Option[int] =
    if (m.keys().contains(k)) Some(m.get(k)) else None

  pure def specRemove(m: int -> int, k: int): int -> int =
    m.keys().exclude(Set(k)).mapBy(key => m.get(key))

  // ---------------------------------------------------------------- state machine

  action init = all {
    table' = emptyTable(INITIAL_CAPACITY),
    model' = Map(),
    lastCall' = NoCall,
  }

  action putAction(k: int, v: int): bool = {
    val r = implPut(table, k, v)
    all {
      table' = r.table,
      model' = model.put(k, v),
      lastCall' = PutCall({ key: k, impl: r.old, spec: specGet(model, k) }),
    }
  }

  action removeAction(k: int): bool = {
    val r = implRemove(table, k)
    all {
      table' = r.table,
      model' = specRemove(model, k),
      lastCall' = RemoveCall({ key: k, impl: r.old, spec: specGet(model, k), reinserted: r.reinserted }),
    }
  }

  action step = {
    nondet k = KEYS.oneOf()
    nondet v = VALUES.oneOf()
    any {
      putAction(k, v),
      removeAction(k),
    }
  }

  // ---------------------------------------------------------------- invariants

  invariant capacityMatchesSlots: bool = table.slots.length() == table.capacity

  /// The capacity only grows by doubling.
  invariant capacityIsInitialTimesPowerOfTwo: bool =
    0.to(10).exists(n => INITIAL_CAPACITY * 2^n == table.capacity)

  invariant entriesCountsUsedSlots: bool = table.entries == usedEntries(table).length()

  /// After every call, the table is below the load factor, so it always has a free slot.
  invariant loadFactorBound: bool =
    table.entries * LOAD_FACTOR_DEN < table.capacity * LOAD_FACTOR_NUM

  invariant uniqueKeys: bool = implKeySet(table).size() == table.entries

  /// The linear-probing invariant: there is no free slot between the home slot
  /// of a key and the slot that holds it. Without it, `get` stops early and
  /// misses the key. `remove` must keep it with `rehashCluster`.
  invariant probeChainsUnbroken: bool =
    table.slots.indices().forall(p =>
      match table.slots[p] {
        | Free => true
        | Used(e) => {
            val home = index(e.key, table.capacity)
            val distance = (p - home + table.capacity) % table.capacity
            0.to(distance).forall(j => table.slots[(home + j) % table.capacity] != Free)
          }
      })

  /// The table holds exactly the abstract map.
  invariant abstraction: bool =
    usedEntries(table).foldl(Map(), (acc, e) => acc.put(e.key, e.value)) == model

  /// `get` finds every key of the abstract map, and no other key.
  invariant getAgrees: bool = KEYS.forall(k => implGet(table, k) == specGet(model, k))

  invariant keySetAgrees: bool = implKeySet(table) == model.keys()

  invariant iteratorYieldsEveryEntry: bool = and {
    implIterator(table).length() == model.keys().size(),
    implIterator(table).foldl(true, (ok, kv) => ok and specGet(model, kv._1) == Some(kv._2)),
  }

  /// `put` and `remove` return the old value of the abstract map.
  invariant resultsAgree: bool =
    match lastCall {
      | NoCall => true
      | PutCall(c) => c.impl == c.spec
      | RemoveCall(c) => c.impl == c.spec
    }

  // ---------------------------------------------------------------- observations

  observation resized: bool = table.capacity > INITIAL_CAPACITY
  observation resizedTwice: bool = table.capacity >= 4 * INITIAL_CAPACITY
  observation putUpdatedExistingKey: bool =
    match lastCall {
      | PutCall(c) => c.impl != None
      | _ => false
    }
  observation removedPresentKey: bool =
    match lastCall {
      | RemoveCall(c) => c.impl != None
      | _ => false
    }
  /// `rehashCluster` moved at least one entry.
  observation removeReinsertedCluster: bool =
    match lastCall {
      | RemoveCall(c) => c.reinserted > 0
      | _ => false
    }
  /// A probe chain wraps from the last slot to slot 0.
  observation chainWraps: bool =
    table.slots.indices().exists(p =>
      match table.slots[p] {
        | Free => false
        | Used(e) => p < index(e.key, table.capacity)
      })
}

/// Initial capacity 2 and load factor 3/4. The keys collide at capacities 2,
/// 4 and 8, and keys 7 and 15 make chains that wrap.
module HashMapSmall {
  import HashMap(
    KEYS = Set(0, 3, 4, 7, 8, 15),
    VALUES = Set(10, 20),
    INITIAL_CAPACITY = 2,
    LOAD_FACTOR_NUM = 3,
    LOAD_FACTOR_DEN = 4,
  ).*
}
