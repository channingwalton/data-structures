class QueueSuite extends munit.FunSuite {
  test("enqueue and dequeue") {
    val q = new Queue[Int](10)
    assert(q.empty)
    q.enqueue(1).enqueue(2)
    assert(q.dequeue() == Some(1))
    assert(q.dequeue() == Some(2))
    assert(q.dequeue() == None)
  }

  test("cannot enqueue full buffer") {
    val q = new Queue[Int](2)
    q.enqueue(1).enqueue(2)
    intercept[IllegalStateException] {
      q.enqueue(3)
    }
  }

}
