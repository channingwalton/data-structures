class QueueSuite extends munit.FunSuite:
  test("enqueue and dequeue") {
    val q = new Queue[Int](10)
    assert(q.empty)
    val _ = q.enqueue(1).enqueue(2)
    assert(q.dequeue().contains(1))
    assert(q.dequeue().contains(2))
    assert(q.dequeue().isEmpty)
  }

  test("cannot enqueue full buffer") {
    val q = new Queue[Int](2)
    val _ = q.enqueue(1).enqueue(2)
    val _ = intercept[IllegalStateException] {
      val _ = q.enqueue(3)
    }
    // Check that the queue still contains the original elements
    assert(q.dequeue().contains(1))
    assert(q.dequeue().contains(2))
    assert(q.dequeue().isEmpty)
    // Ensure we can enqueue again after dequeueing
    val _ = q.enqueue(4)
    assert(q.dequeue().contains(4))

    assert
  }

  test("cannot dequeue empty buffer") {
    val q = new Queue[Int](2)
    assert(q.dequeue().isEmpty)
  }

  test("cannot construct queue with size < 1") {
    intercept[AssertionError] {
      val _ = new Queue[Int](0)
    }
  }
