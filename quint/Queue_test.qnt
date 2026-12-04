// -*- mode: Bluespec; -*-
/// Scenario tests for Queue.qnt. They follow src/test/scala/QueueSuite.scala.
module Queue_test {
  import Queue(CAP = 3, VALUES = Set(1, 2, 3)).* from "./Queue"

  /// The Scala constructor asserts maxLength > 0.
  run capacityAssumptionTest = assert(CAP > 0)

  run enqueueAndDequeueTest =
    init
      .then(enqueue(1))
      .then(enqueue(2))
      .then(dequeue)
      .expect(dequeued == List(1) and contents(ring) == List(Full(2)))

  run cannotEnqueueFullBufferTest =
    init
      .then(enqueue(1))
      .then(enqueue(2))
      .then(enqueue(3))
      .expect(isFull(ring))
      .then(enqueue(1).fail())

  run cannotDequeueEmptyBufferTest =
    init.then(dequeue.fail())

  run dequeueReleasesTheRemovedReferenceTest =
    init
      .then(enqueue(1))
      .then(dequeue)
      .expect(ring.slots == List(Empty, Empty, Empty))

  run wrapAroundTest =
    init
      .then(enqueue(1))
      .then(enqueue(2))
      .then(enqueue(3))
      .then(dequeue)
      .then(enqueue(1))
      .expect(and {
        ring.rear == 1,
        ring.front == 1,
        contents(ring) == List(Full(2), Full(3), Full(1)),
        ringConsistent,
        fifo,
      })
}
