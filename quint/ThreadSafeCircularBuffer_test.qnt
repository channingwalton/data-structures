// -*- mode: Bluespec; -*-
/// Scenario tests for ThreadSafeCircularBuffer.qnt. They follow
/// src/test/scala/ThreadSafeCircularBufferSuite.scala.
module ThreadSafeCircularBuffer_test {
  import ThreadSafeCircularBuffer(CAPACITY = 2, THREADS = Set(1, 2), USE_LOCK = true).* from "./ThreadSafeCircularBuffer"

  /// The Scala constructor asserts capacity > 0.
  run capacityAssumptionTest = assert(CAPACITY > 0)

  /// All the statements of one enqueue call by thread t.
  action enqueueCall(t: ThreadId): bool =
    startEnqueue(t).then(enqWrite(t)).then(enqAdvance(t)).then(enqCount(t))

  /// All the statements of one dequeue call by thread t.
  action dequeueCall(t: ThreadId): bool =
    startDequeue(t).then(deqRead(t)).then(deqClear(t)).then(deqAdvance(t)).then(deqCount(t))

  run canDequeueSingleItemTest =
    init
      .then(enqueueCall(1))
      .then(dequeueCall(2))
      .expect(dequeued == List(Full(1)) and buffer.currentSize == 0)

  run enqueueFailsWhenBufferIsFullTest =
    init
      .then(enqueueCall(1))
      .then(enqueueCall(2))
      .expect(reachedFull)
      .then(startEnqueue(1).fail())

  run dequeueReleasesTheRemovedReferenceTest =
    init
      .then(enqueueCall(1))
      .then(dequeueCall(1))
      .expect(buffer.slots == List(Empty, Empty))

  run bufferWrapsAroundTest =
    init
      .then(enqueueCall(1))
      .then(enqueueCall(1))
      .then(dequeueCall(2))
      .then(enqueueCall(2))
      .expect(and {
        buffer.rear == 1,
        contents(buffer) == List(Full(2), Full(3)),
        ringConsistent,
        fifo,
      })

  /// While thread 1 is in a call, thread 2 cannot enter `synchronized`.
  run lockBlocksSecondThreadTest =
    init
      .then(startEnqueue(1))
      .then(enqWrite(1))
      .expect(lock == HeldBy(1))
      .then(startEnqueue(2).fail())
}

/// The race that the lock prevents, as a fixed trace.
module ThreadSafeCircularBufferRace_test {
  import ThreadSafeCircularBuffer(CAPACITY = 2, THREADS = Set(1, 2), USE_LOCK = false).* from "./ThreadSafeCircularBuffer"

  /// Both threads write to slot 0 before either advances `rear`, so value 1
  /// is lost and slot 1 stays null.
  run lostValueWithoutLockTest =
    init
      .then(startEnqueue(1))
      .then(startEnqueue(2))
      .then(enqWrite(1))
      .then(enqWrite(2))
      .then(enqAdvance(1))
      .then(enqAdvance(2))
      .then(enqCount(1))
      .then(enqCount(2))
      .expect(and {
        quiescent,
        buffer.slots == List(Full(2), Empty),
        buffer.currentSize == 2,
        not(fifo),
      })
}
