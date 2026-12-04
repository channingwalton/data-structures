// -*- mode: Bluespec; -*-
/**
 * Circular buffer that several threads share. Each method body is in a
 * `synchronized` block.
 *
 * Source: src/main/scala/ThreadSafeCircularBuffer.scala
 *
 * Granularity: each statement inside `enqueue` and `dequeue` is one atomic
 * step, so the steps of different threads can interleave. The monitor lock is
 * explicit. A thread takes the lock and makes the size check in one step, and
 * it releases the lock in the step of its last statement.
 *
 * USE_LOCK = false removes the lock. That instance is a counterexample demo:
 * a simulation finds a lost or duplicated value.
 *
 * A call that fails the size check (enqueue on a full buffer, dequeue on an
 * empty buffer) changes no shared state, so the model leaves it out. The
 * methods `isEmpty` and `size` only read, so the model leaves them out too.
 *
 * Statement granularity treats `rear = (rear + 1) % capacity` and
 * `currentSize += 1` as atomic. The real read-modify-write can interleave at
 * a finer grain, which gives more races when there is no lock, not fewer.
 */
module ThreadSafeCircularBuffer {
  /// The constructor requires CAPACITY > 0.
  const CAPACITY: int
  const THREADS: Set[ThreadId]
  /// true models the `synchronized` blocks. false removes them.
  const USE_LOCK: bool

  type ThreadId = int

  /// One slot of the array. `Empty` is `null`.
  type Slot = Empty | Full(int)

  type Buffer = { slots: List[Slot], front: int, rear: int, currentSize: int }

  /// The monitor of the buffer object.
  type Lock = Free | HeldBy(ThreadId)

  /// The statement that the thread runs next.
  type Pc =
    | Idle        // not in a call
    | EnqWrite    // buffer(rear) = item
    | EnqAdvance  // rear = (rear + 1) % capacity
    | EnqCount    // currentSize += 1; return Right(this)
    | DeqRead     // val item = buffer(front)
    | DeqClear    // buffer(front) = null
    | DeqAdvance  // front = (front + 1) % capacity
    | DeqCount    // currentSize -= 1; return Some(item)

  /// `item` is the value to enqueue, or the value that dequeue read.
  type ThreadState = { pc: Pc, item: Slot }

  var buffer: Buffer
  var threads: ThreadId -> ThreadState
  var lock: Lock
  /// The next fresh value to enqueue. Each value is enqueued at most once.
  var nextItem: int
  /// The value of each enqueue call that returned Right, in return order.
  var enqueued: List[int]
  /// The value of each dequeue call that returned Some, in return order.
  var dequeued: List[Slot]

  // ---------------------------------------------------------------- functional layer

  pure val idleThread: ThreadState = { pc: Idle, item: Empty }

  pure def emptyBuffer(capacity: int): Buffer = {
    slots: range(0, capacity).foldl(List(), (acc, _) => acc.append(Empty)),
    front: 0,
    rear: 0,
    currentSize: 0,
  }

  pure def canAcquire(useLock: bool, l: Lock): bool =
    not(useLock) or l == Free

  pure def acquire(useLock: bool, t: ThreadId): Lock =
    if (useLock) HeldBy(t) else Free

  pure def capacityOf(b: Buffer): int = b.slots.length()

  // enqueue: `if (currentSize == capacity) Left(...) else { ... }`
  pure def canStartEnqueue(b: Buffer, ts: ThreadState): bool =
    ts.pc == Idle and b.currentSize != capacityOf(b)

  pure def writeRear(b: Buffer, s: Slot): Buffer =
    { ...b, slots: b.slots.replaceAt(b.rear, s) }

  pure def advanceRear(b: Buffer): Buffer =
    { ...b, rear: (b.rear + 1) % capacityOf(b) }

  pure def incrementSize(b: Buffer): Buffer =
    { ...b, currentSize: b.currentSize + 1 }

  // dequeue: `if (currentSize == 0) None else { ... }`
  pure def canStartDequeue(b: Buffer, ts: ThreadState): bool =
    ts.pc == Idle and b.currentSize != 0

  pure def readFront(b: Buffer): Slot = b.slots[b.front]

  pure def clearFront(b: Buffer): Buffer =
    { ...b, slots: b.slots.replaceAt(b.front, Empty) }

  pure def advanceFront(b: Buffer): Buffer =
    { ...b, front: (b.front + 1) % capacityOf(b) }

  pure def decrementSize(b: Buffer): Buffer =
    { ...b, currentSize: b.currentSize - 1 }

  pure def valueOf(s: Slot): int =
    match s {
      | Full(a) => a
      | Empty => -1 // enqueue always writes a Full slot, so this does not occur
    }

  /// The positions from `front` to `rear`, in queue order.
  pure def livePositions(b: Buffer): List[int] =
    range(0, b.currentSize).foldl(List(), (acc, i) => acc.append((b.front + i) % capacityOf(b)))

  /// The abstraction function: the values in the buffer, oldest first.
  pure def contents(b: Buffer): List[Slot] =
    livePositions(b).foldl(List(), (acc, p) => acc.append(b.slots[p]))

  /// The representation invariant of the ring buffer.
  pure def ringConsistentFor(b: Buffer): bool = and {
    0 <= b.currentSize,
    b.currentSize <= capacityOf(b),
    0 <= b.front and b.front < capacityOf(b),
    b.rear == (b.front + b.currentSize) % capacityOf(b),
    b.slots.indices().forall(p =>
      livePositions(b).foldl(false, (found, q) => found or q == p) iff b.slots[p] != Empty),
  }

  pure def asSlots(values: List[int]): List[Slot] =
    values.foldl(List(), (acc, a) => acc.append(Full(a)))

  // ---------------------------------------------------------------- state machine

  action init = all {
    buffer' = emptyBuffer(CAPACITY),
    threads' = THREADS.mapBy(_ => idleThread),
    lock' = Free,
    nextItem' = 1,
    enqueued' = List(),
    dequeued' = List(),
  }

  /// Takes the lock and passes the full check.
  action startEnqueue(t: ThreadId): bool = all {
    canAcquire(USE_LOCK, lock),
    canStartEnqueue(buffer, threads.get(t)),
    buffer' = buffer,
    threads' = threads.set(t, { pc: EnqWrite, item: Full(nextItem) }),
    lock' = acquire(USE_LOCK, t),
    nextItem' = nextItem + 1,
    enqueued' = enqueued,
    dequeued' = dequeued,
  }

  /// One statement of a call in progress. `release` is true for the last
  /// statement, which also leaves the `synchronized` block.
  action statement(t: ThreadId, b: Buffer, ts: ThreadState, release: bool): bool = all {
    buffer' = b,
    threads' = threads.set(t, ts),
    lock' = if (release) Free else lock,
    nextItem' = nextItem,
    enqueued' = enqueued,
    dequeued' = dequeued,
  }

  action enqWrite(t: ThreadId): bool = {
    val ts = threads.get(t)
    all {
      ts.pc == EnqWrite,
      statement(t, writeRear(buffer, ts.item), { ...ts, pc: EnqAdvance }, false),
    }
  }

  action enqAdvance(t: ThreadId): bool = all {
    threads.get(t).pc == EnqAdvance,
    statement(t, advanceRear(buffer), { ...threads.get(t), pc: EnqCount }, false),
  }

  action enqCount(t: ThreadId): bool = all {
    threads.get(t).pc == EnqCount,
    buffer' = incrementSize(buffer),
    threads' = threads.set(t, idleThread),
    lock' = Free,
    nextItem' = nextItem,
    enqueued' = enqueued.append(valueOf(threads.get(t).item)),
    dequeued' = dequeued,
  }

  /// Takes the lock and passes the empty check.
  action startDequeue(t: ThreadId): bool = all {
    canAcquire(USE_LOCK, lock),
    canStartDequeue(buffer, threads.get(t)),
    buffer' = buffer,
    threads' = threads.set(t, { pc: DeqRead, item: Empty }),
    lock' = acquire(USE_LOCK, t),
    nextItem' = nextItem,
    enqueued' = enqueued,
    dequeued' = dequeued,
  }

  action deqRead(t: ThreadId): bool = all {
    threads.get(t).pc == DeqRead,
    statement(t, buffer, { pc: DeqClear, item: readFront(buffer) }, false),
  }

  action deqClear(t: ThreadId): bool = all {
    threads.get(t).pc == DeqClear,
    statement(t, clearFront(buffer), { ...threads.get(t), pc: DeqAdvance }, false),
  }

  action deqAdvance(t: ThreadId): bool = all {
    threads.get(t).pc == DeqAdvance,
    statement(t, advanceFront(buffer), { ...threads.get(t), pc: DeqCount }, false),
  }

  action deqCount(t: ThreadId): bool = all {
    threads.get(t).pc == DeqCount,
    buffer' = decrementSize(buffer),
    threads' = threads.set(t, idleThread),
    lock' = Free,
    nextItem' = nextItem,
    enqueued' = enqueued,
    dequeued' = dequeued.append(threads.get(t).item),
  }

  action step = {
    nondet t = THREADS.oneOf()
    any {
      startEnqueue(t),
      enqWrite(t),
      enqAdvance(t),
      enqCount(t),
      startDequeue(t),
      deqRead(t),
      deqClear(t),
      deqAdvance(t),
      deqCount(t),
    }
  }

  // ---------------------------------------------------------------- invariants

  def busy(t: ThreadId): bool = threads.get(t).pc != Idle

  /// No call is in progress. The buffer fields are only meaningful here,
  /// because a call changes them one statement at a time.
  val quiescent: bool = THREADS.forall(t => not(busy(t)))

  /// With the lock, at most one thread is in a call, and it holds the lock.
  invariant mutualExclusion: bool =
    USE_LOCK implies THREADS.forall(t => busy(t) iff lock == HeldBy(t))

  /// The buffer fields agree with each other when no call is in progress.
  invariant ringConsistent: bool =
    quiescent implies ringConsistentFor(buffer)

  /// Values leave in the order that they arrived, and the buffer holds exactly
  /// the values that are not yet dequeued. No value is lost or duplicated.
  invariant fifo: bool =
    quiescent implies and {
      dequeued == asSlots(enqueued.slice(0, dequeued.length())),
      contents(buffer) == asSlots(enqueued.slice(dequeued.length(), enqueued.length())),
    }

  // ---------------------------------------------------------------- observations

  observation enqueueCompleted: bool = enqueued.length() > 0
  observation dequeueCompleted: bool = dequeued.length() > 0
  observation reachedFull: bool = quiescent and buffer.currentSize == CAPACITY
  observation rearWrapped: bool = enqueued.length() > CAPACITY
  /// Two calls are in progress at the same time. Reachable only without the lock.
  val twoCallsOverlap: bool = THREADS.exists(t1 => THREADS.exists(t2 => t1 != t2 and busy(t1) and busy(t2)))
}

/// The real code: every method body is `synchronized`.
module ThreadSafeCircularBufferLocked {
  import ThreadSafeCircularBuffer(CAPACITY = 2, THREADS = Set(1, 2, 3), USE_LOCK = true).*
}

/// Counterexample demo: the same code without `synchronized`.
module ThreadSafeCircularBufferUnlocked {
  import ThreadSafeCircularBuffer(CAPACITY = 2, THREADS = Set(1, 2, 3), USE_LOCK = false).*
}
