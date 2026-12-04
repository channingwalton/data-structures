// -*- mode: Bluespec; -*-
/**
 * Immutable vector on a backing array with spare capacity.
 *
 * Source: src/main/scala/Vector.scala
 *
 * The state mirrors the Scala fields: `storage` (the backing array, so its
 * length is the capacity) and `actualSize`. The abstract specification is a
 * separate list that changes with each operation. The invariants say that
 * the first `actualSize` slots of `storage` hold that list, and that the
 * queries (`get`, `foldLeft`, `iterator`) agree with it.
 *
 * The client can start from `Vector.empty` or from the constructor with any
 * small array, so the model also covers a backing array with no spare slots,
 * and one of length 0.
 *
 * `map` and `filter` take a function. The model picks the function from a
 * small fixed set. `Array.ofDim[Int]` fills new slots with 0, so the model
 * does too. Exceptions (`require` in the constructor, `next()` on an
 * exhausted iterator) are out of scope.
 */
module Vector {
  type Option[a] = Some(a) | None

  /// The values that a client can put in a vector.
  const VALUES: Set[int]
  /// The longest array that a client gives to the constructor in `init`.
  const MAX_INITIAL_ARRAY: int

  type Vec = { storage: List[int], actualSize: int }

  /// The functions that `map` can apply.
  type Fn = AddOne | Double
  /// The predicates that `filter` can apply.
  type Pred = IsEven | GreaterThanOne

  /// The most recent operation. It lets an observation show that each action fired.
  type Op = NoOp | AppendOp | PrependOp | MapOp | FilterOp

  var vec: Vec
  /// The abstract vector.
  var model: List[int]
  var lastOp: Op

  // ---------------------------------------------------------------- functional layer

  pure def max(a: int, b: int): int = if (a > b) a else b

  pure def applyFn(f: Fn, a: int): int =
    match f {
      | AddOne => a + 1
      | Double => a * 2
    }

  pure def holds(p: Pred, a: int): bool =
    match p {
      | IsEven => a % 2 == 0
      | GreaterThanOne => a > 1
    }

  pure def capacity(v: Vec): int = v.storage.length()

  /// `Array.ofDim[Int](n)`
  pure def ofDim(n: int): List[int] = range(0, n).foldl(List(), (acc, _) => acc.append(0))

  /// `Array.copy(src, srcPos, dest, destPos, length)`
  pure def arrayCopy(src: List[int], srcPos: int, dest: List[int], destPos: int, count: int): List[int] =
    range(0, count).foldl(dest, (d, i) => d.replaceAt(destPos + i, src[srcPos + i]))

  /// The constructor `Vector(elements, actualSize)`. It clones `elements`,
  /// which does not matter in a model with value semantics.
  pure def construct(elements: List[int], actualSize: int): Vec =
    { storage: elements, actualSize: actualSize }

  pure val emptyVec: Vec = construct(ofDim(8), 0)

  /// `newArray`: the same capacity if there is a spare slot, else max(8, 2 × capacity).
  pure def newArray(v: Vec): List[int] =
    ofDim(if (v.actualSize < capacity(v)) capacity(v) else max(8, capacity(v) * 2))

  pure def implAppend(v: Vec, a: int): Vec = {
    val copied = arrayCopy(v.storage, 0, newArray(v), 0, v.actualSize)
    construct(copied.replaceAt(v.actualSize, a), v.actualSize + 1)
  }

  pure def implPrepend(v: Vec, a: int): Vec = {
    val copied = arrayCopy(v.storage, 0, newArray(v), 1, v.actualSize)
    construct(copied.replaceAt(0, a), v.actualSize + 1)
  }

  pure def implGet(v: Vec, index: int): Option[int] =
    if (index >= 0 and index < v.actualSize) Some(v.storage[index]) else None

  pure def implMap(v: Vec, f: Fn): Vec = {
    val mapped = range(0, v.actualSize).foldl(ofDim(v.actualSize), (arr, i) =>
      arr.replaceAt(i, applyFn(f, v.storage[i])))
    construct(mapped, v.actualSize)
  }

  pure def implFoldLeft(v: Vec, z: b, f: (b, int) => b): b =
    range(0, v.actualSize).foldl(z, (acc, i) => f(acc, v.storage[i]))

  pure def implFilter(v: Vec, p: Pred): Vec = {
    val scan = range(0, v.actualSize).foldl({ temp: ofDim(v.actualSize), count: 0 }, (s, i) =>
      if (holds(p, v.storage[i])) { temp: s.temp.replaceAt(s.count, v.storage[i]), count: s.count + 1 }
      else s)
    construct(arrayCopy(scan.temp, 0, ofDim(scan.count), 0, scan.count), scan.count)
  }

  /// The elements that `iterator` yields: `next()` while `index < actualSize`.
  pure def implIterator(v: Vec): List[int] =
    range(0, v.actualSize).foldl(List(), (out, i) => out.append(v.storage[i]))

  // The abstract operations.

  pure def specGet(m: List[int], index: int): Option[int] =
    if (index >= 0 and index < m.length()) Some(m[index]) else None

  pure def specMap(m: List[int], f: Fn): List[int] =
    m.foldl(List(), (acc, a) => acc.append(applyFn(f, a)))

  pure def specFilter(m: List[int], p: Pred): List[int] =
    m.select(a => holds(p, a))

  // ---------------------------------------------------------------- state machine

  /// `Vector.empty`, or the constructor with an array of up to
  /// MAX_INITIAL_ARRAY values and any valid size.
  action init = any {
    all {
      vec' = emptyVec,
      model' = List(),
      lastOp' = NoOp,
    },
    {
      nondet arrayLength = 0.to(MAX_INITIAL_ARRAY).oneOf()
      nondet values = 0.to(MAX_INITIAL_ARRAY).setOfMaps(VALUES).oneOf()
      nondet actualSize = 0.to(arrayLength).oneOf()
      val elements = range(0, arrayLength).foldl(List(), (acc, i) => acc.append(values.get(i)))
      all {
        vec' = construct(elements, actualSize),
        model' = elements.slice(0, actualSize),
        lastOp' = NoOp,
      }
    },
  }

  action appendAction(a: int): bool = all {
    vec' = implAppend(vec, a),
    model' = model.append(a),
    lastOp' = AppendOp,
  }

  action prependAction(a: int): bool = all {
    vec' = implPrepend(vec, a),
    model' = List(a).concat(model),
    lastOp' = PrependOp,
  }

  action mapAction(f: Fn): bool = all {
    vec' = implMap(vec, f),
    model' = specMap(model, f),
    lastOp' = MapOp,
  }

  action filterAction(p: Pred): bool = all {
    vec' = implFilter(vec, p),
    model' = specFilter(model, p),
    lastOp' = FilterOp,
  }

  action step = {
    nondet a = VALUES.oneOf()
    nondet f = Set(AddOne, Double).oneOf()
    nondet p = Set(IsEven, GreaterThanOne).oneOf()
    any {
      appendAction(a),
      prependAction(a),
      mapAction(f),
      filterAction(p),
    }
  }

  // ---------------------------------------------------------------- invariants

  /// The constructor's `require`: the size is within the backing array.
  invariant sizeWithinCapacity: bool =
    0 <= vec.actualSize and vec.actualSize <= capacity(vec)

  /// The first `actualSize` slots hold the abstract vector.
  invariant abstraction: bool = vec.storage.slice(0, vec.actualSize) == model

  /// The growth policy wastes at most half the array, except for the minimum of 8.
  invariant capacityBound: bool = capacity(vec) <= max(8, 2 * vec.actualSize)

  invariant getAgrees: bool =
    range(-1, vec.actualSize + 2).foldl(true, (ok, i) => ok and implGet(vec, i) == specGet(model, i))

  /// A fold that is not commutative shows the order of the elements.
  invariant foldLeftAgrees: bool =
    implFoldLeft(vec, 0, (acc, a) => acc * 10 + a) == model.foldl(0, (acc, a) => acc * 10 + a)

  invariant iteratorAgrees: bool = implIterator(vec) == model

  // ---------------------------------------------------------------- observations

  observation appendFired: bool = lastOp == AppendOp
  observation prependFired: bool = lastOp == PrependOp
  observation mapFired: bool = lastOp == MapOp
  observation filterFired: bool = lastOp == FilterOp and model.length() > 0
  /// The backing array doubled past the minimum of 8.
  observation grewPastEight: bool = capacity(vec) >= 16
  /// filter or map left a full backing array smaller than 8.
  observation exactFitBelowEight: bool = and {
    lastOp == MapOp or lastOp == FilterOp,
    capacity(vec) == vec.actualSize,
    capacity(vec) < 8,
    vec.actualSize > 0,
  }
}

module VectorSmall {
  import Vector(VALUES = Set(1, 2, 3), MAX_INITIAL_ARRAY = 3).*
}
