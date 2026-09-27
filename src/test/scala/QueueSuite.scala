class QueueSuite extends munit.FunSuite:
  test("dequeue releases the removed reference") {
    val queue = Queue[AnyRef](2)
    val removed = new Object
    val remaining = new Object
    assert(queue.enqueue(removed).isRight)
    assert(queue.enqueue(remaining).isRight)
    assertEquals(queue.dequeue(), Some(removed))

    // Inspect storage to avoid depending on garbage collection timing.
    val field = queue.getClass.getDeclaredField("queue")
    field.setAccessible(true)
    val storage = field.get(queue).asInstanceOf[Array[AnyRef]]
    assert(!storage.exists(_ eq removed))
    assertEquals(queue.dequeue(), Some(remaining))
    assert(queue.empty)
  }

  test("enqueue and dequeue") {
    val q = new Queue[Int](10)
    assert(q.empty)
    val _ = q.enqueue(1).flatMap(_.enqueue(2))
    assert(q.dequeue().contains(1))
    assert(q.dequeue().contains(2))
    assert(q.dequeue().isEmpty)
  }

  test("cannot enqueue full buffer") {
    val q = new Queue[Int](2)
    val _ = q.enqueue(1).flatMap(_.enqueue(2))
    assert(q.enqueue(3).isLeft)
    // Check that the queue still contains the original elements
    assert(q.dequeue().contains(1))
    assert(q.dequeue().contains(2))
    assert(q.dequeue().isEmpty)
    // Ensure we can enqueue again after dequeueing
    val _ = q.enqueue(4)
    assert(q.dequeue().contains(4))
  }

  test("cannot dequeue empty buffer") {
    val q = new Queue[Int](2)
    assert(q.dequeue().isEmpty)
  }

  test("cannot construct queue with size < 1") {
    intercept[AssertionError] {
      Queue[Int](0)
    }
  }
