class BankersQueueSuite extends munit.FunSuite:

  test("empty queue is empty") {
    val q = BankersQueue.empty[Int]
    assert(q.isEmpty)
    assertEquals(q.size, 0)
    assertEquals(q.peek, None)
    assertEquals(q.dequeue, None)
  }

  test("enqueue makes the queue non-empty") {
    val q = BankersQueue.empty[Int].enqueue(1)
    assert(!q.isEmpty)
    assertEquals(q.size, 1)
    assertEquals(q.peek, Some(1))
  }

  test("dequeue returns elements in FIFO order") {
    val q = BankersQueue(1, 2, 3)
    val (a, q1) = q.dequeue.get
    val (b, q2) = q1.dequeue.get
    val (c, q3) = q2.dequeue.get
    assertEquals(a, 1)
    assertEquals(b, 2)
    assertEquals(c, 3)
    assert(q3.isEmpty)
  }

  test("toList preserves FIFO order") {
    val q = BankersQueue(1, 2, 3, 4, 5)
    assertEquals(q.toList, List(1, 2, 3, 4, 5))
  }

  test("interleaved enqueue and dequeue") {
    val q = BankersQueue.empty[Int].enqueue(1).enqueue(2)
    val (a, q1) = q.dequeue.get
    val q2 = q1.enqueue(3).enqueue(4)
    assertEquals(a, 1)
    assertEquals(q2.toList, List(2, 3, 4))
  }

  test("the original queue is unchanged after enqueue") {
    val q = BankersQueue(1, 2)
    val _ = q.enqueue(3)
    assertEquals(q.toList, List(1, 2))
  }

  test("size is maintained across many operations") {
    val q = (1 to 100).foldLeft(BankersQueue.empty[Int])(_.enqueue(_))
    assertEquals(q.size, 100)
    assertEquals(q.toList, (1 to 100).toList)
  }

  test("draining a queue built from many enqueues yields FIFO order") {
    val q = (1 to 50).foldLeft(BankersQueue.empty[Int])(_.enqueue(_))
    val drained = LazyList
      .unfold(q)(_.dequeue.map((a, rest) => (a, rest)))
      .toList
    assertEquals(drained, (1 to 50).toList)
  }
