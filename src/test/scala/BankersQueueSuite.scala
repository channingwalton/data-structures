class BankersQueueSuite extends munit.FunSuite:
  test("empty queue") {
    val q = BankersQueue.empty[Int]
    assert(q.isEmpty)
    assertEquals(q.size, 0)
    assert(q.peek.isEmpty)
    assert(q.dequeue.isEmpty)
  }

  test("enqueue and dequeue in FIFO order") {
    val q = BankersQueue.empty[Int].enqueue(1).enqueue(2).enqueue(3)
    assertEquals(q.size, 3)
    assertEquals(q.peek, Some(1))

    val Some((a, q1)) = q.dequeue: @unchecked
    val Some((b, q2)) = q1.dequeue: @unchecked
    val Some((c, q3)) = q2.dequeue: @unchecked
    assertEquals(List(a, b, c), List(1, 2, 3))
    assert(q3.isEmpty)
    assert(q3.dequeue.isEmpty)
  }

  test("varargs constructor preserves order") {
    assertEquals(BankersQueue(1, 2, 3, 4, 5).toList, List(1, 2, 3, 4, 5))
  }

  test("interleaved enqueue and dequeue") {
    val q = BankersQueue(1, 2)
    val Some((a, q1)) = q.dequeue: @unchecked
    assertEquals(a, 1)
    val q2 = q1.enqueue(3).enqueue(4)
    assertEquals(q2.toList, List(2, 3, 4))
  }

  test("persistence: old versions remain usable") {
    val q = BankersQueue(1, 2, 3)
    val Some((_, q1)) = q.dequeue: @unchecked
    val forked1 = q1.enqueue(4)
    val forked2 = q1.enqueue(5)
    // the original and both forks are unaffected by each other
    assertEquals(q.toList, List(1, 2, 3))
    assertEquals(forked1.toList, List(2, 3, 4))
    assertEquals(forked2.toList, List(2, 3, 5))
  }

  test("drains a large queue in order") {
    val n = 1000
    val q = (1 to n).foldLeft(BankersQueue.empty[Int])(_.enqueue(_))
    val drained = List.unfold(q)(_.dequeue)
    assertEquals(drained, (1 to n).toList)
  }

  test("toString lists elements front to back") {
    assertEquals(BankersQueue(1, 2, 3).toString, "BankersQueue(1, 2, 3)")
  }
