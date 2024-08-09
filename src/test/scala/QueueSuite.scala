class QueueSuite extends munit.FunSuite:
  test("enqueue and dequeue") {
    val q = new Queue[Int](10)
    assert(q.empty)
    val _ = q.enqueue(1).enqueue(2)
    assert(q.dequeue() == Some(1))
    assert(q.dequeue() == Some(2))
    assert(q.dequeue() == None)
  }

  test("cannot enqueue full buffer") {
    val q = new Queue[Int](2)
    val _ = q.enqueue(1).enqueue(2)
    intercept[IllegalStateException] {
      val _ = q.enqueue(3)
    }
  }

  test("cannot dequeue empty buffer") {
    val q = new Queue[Int](2)
    assert(q.dequeue() == None)
  }

  test("throws exception when enqueueing to full buffer") {
    val q = new Queue[Int](2)
    val _ = q.enqueue(1).enqueue(2)
    intercept[IllegalStateException] {
      val _ = q.enqueue(3)
    }
  }
  test("cannot construct queue with size < 1") {
    intercept[AssertionError] {
      val _ = new Queue[Int](0)
    }
  }
