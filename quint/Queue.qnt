// -*- mode: Bluespec; -*-
/**
 * Circular queue with a fixed capacity.
 *
 * Source: src/main/scala/Queue.scala
 *
 * The state mirrors the Scala fields: the slot array, `front`, `rear` and
 * `size`. The abstract specification is the call history: the values that
 * enqueue accepted (`enqueued`) and the values that dequeue returned
 * (`dequeued`). The queue is correct when the values come out in the order
 * that they went in, and the ring holds exactly the values that are not yet
 * dequeued.
 *
 * A call that fails (enqueue on a full queue, dequeue on an empty queue) does
 * not change the state, so the model leaves it out: the matching action is
 * disabled.
 */
module Queue {
  /// `maxLength` in the Scala code. The constructor requires CAP > 0.
  const CAP: int
  /// The values that a client can enqueue.
  const VALUES: Set[int]

  /// One slot of the array. `Empty` is the `null` that dequeue writes back.
  type Slot = Empty | Full(int)

  type Ring = { slots: List[Slot], front: int, rear: int, size: int }

  var ring: Ring
  /// Every value that enqueue accepted, in call order.
  var enqueued: List[int]
  /// Every value that dequeue returned, in call order.
  var dequeued: List[int]

  // ---------------------------------------------------------------- functional layer

  pure def emptyRing(cap: int): Ring = {
    slots: range(0, cap).foldl(List(), (acc, _) => acc.append(Empty)),
    front: 0,
    rear: 0,
    size: 0,
  }

  pure def isEmpty(r: Ring): bool = r.size == 0

  pure def isFull(r: Ring): bool = r.size == r.slots.length()

  /// The guard of `enqueue`: the Scala code returns Left("Queue is full") otherwise.
  pure def canEnqueue(r: Ring): bool = not(isFull(r))

  pure def applyEnqueue(r: Ring, a: int): Ring = {
    ...r,
    slots: r.slots.replaceAt(r.rear, Full(a)),
    rear: (r.rear + 1) % r.slots.length(),
    size: r.size + 1,
  }

  /// The guard of `dequeue`: the Scala code returns None otherwise.
  pure def canDequeue(r: Ring): bool = not(isEmpty(r))

  /// The value that dequeue returns. Defined only when the front slot is full.
  pure def frontValue(r: Ring): int =
    match r.slots[r.front] {
      | Full(a) => a
      | Empty => -1 // the Scala code would return Some(null); `ringConsistent` excludes it
    }

  pure def applyDequeue(r: Ring): Ring = {
    ...r,
    slots: r.slots.replaceAt(r.front, Empty),
    front: (r.front + 1) % r.slots.length(),
    size: r.size - 1,
  }

  /// The positions from `front` to `rear`, in queue order.
  pure def livePositions(r: Ring): List[int] =
    range(0, r.size).foldl(List(), (acc, i) => acc.append((r.front + i) % r.slots.length()))

  /// The abstraction function: the values in the ring, oldest first.
  pure def contents(r: Ring): List[Slot] =
    livePositions(r).foldl(List(), (acc, p) => acc.append(r.slots[p]))

  /// The representation invariant of the ring buffer.
  pure def ringConsistentFor(r: Ring): bool = and {
    0 <= r.size,
    r.size <= r.slots.length(),
    0 <= r.front and r.front < r.slots.length(),
    r.rear == (r.front + r.size) % r.slots.length(),
    // the slots from front to rear are full; all the other slots are empty
    r.slots.indices().forall(p =>
      livePositions(r).foldl(false, (found, q) => found or q == p) iff r.slots[p] != Empty),
  }

  pure def asSlots(values: List[int]): List[Slot] =
    values.foldl(List(), (acc, a) => acc.append(Full(a)))

  // ---------------------------------------------------------------- state machine

  action init = all {
    ring' = emptyRing(CAP),
    enqueued' = List(),
    dequeued' = List(),
  }

  action enqueue(a: int): bool = all {
    canEnqueue(ring),
    ring' = applyEnqueue(ring, a),
    enqueued' = enqueued.append(a),
    dequeued' = dequeued,
  }

  action dequeue: bool = all {
    canDequeue(ring),
    ring' = applyDequeue(ring),
    enqueued' = enqueued,
    dequeued' = dequeued.append(frontValue(ring)),
  }

  action step = {
    nondet a = VALUES.oneOf()
    any {
      enqueue(a),
      dequeue,
    }
  }

  // ---------------------------------------------------------------- invariants

  /// The ring buffer fields agree with each other.
  invariant ringConsistent: bool = ringConsistentFor(ring)

  /// Values leave in the order that they arrived, and the ring holds exactly
  /// the values that are not yet dequeued. No value is lost or duplicated.
  invariant fifo: bool = and {
    dequeued == enqueued.slice(0, dequeued.length()),
    contents(ring) == asSlots(enqueued.slice(dequeued.length(), enqueued.length())),
  }

  // ---------------------------------------------------------------- observations

  /// The queue becomes full.
  observation reachedFull: bool = isFull(ring)
  /// A dequeue happened.
  observation dequeuedSome: bool = dequeued.length() > 0
  /// `rear` wrapped past the end of the array.
  observation rearWrapped: bool = enqueued.length() > CAP
  /// The queue became empty again after it held values.
  observation drainedAfterUse: bool = isEmpty(ring) and dequeued.length() > 0
}

/// The instance that `quint run` uses.
module QueueCap3 {
  import Queue(CAP = 3, VALUES = Set(1, 2, 3)).*
}
