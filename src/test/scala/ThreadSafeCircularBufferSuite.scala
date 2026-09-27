class ThreadSafeCircularBufferSuite extends munit.FunSuite:
  test("dequeue releases the removed reference") {
    val buffer = ThreadSafeCircularBuffer[AnyRef](2)
    val removed = new Object
    val remaining = new Object
    assert(buffer.enqueue(removed).isRight)
    assert(buffer.enqueue(remaining).isRight)
    assertEquals(buffer.dequeue(), Some(removed))

    // Inspect storage to avoid depending on garbage collection timing.
    val field = buffer.getClass.getDeclaredField("buffer")
    field.setAccessible(true)
    val storage = field.get(buffer).asInstanceOf[Array[AnyRef]]
    assert(!storage.exists(_ eq removed))
    assertEquals(buffer.dequeue(), Some(remaining))
    assert(buffer.isEmpty)
  }

  test("can construct buffer with valid capacity") {
    val buffer = ThreadSafeCircularBuffer[Int](10)
    assert(buffer.isEmpty)
    assertEquals(buffer.size, 0)
    assertEquals(buffer.capacity, 10)
  }

  test("can enqueue single item") {
    val buffer = ThreadSafeCircularBuffer[Int](10)
    val result = buffer.enqueue(42)
    assert(result.isRight)
    assertEquals(buffer.size, 1)
    assert(!buffer.isEmpty)
  }

  test("can dequeue single item") {
    val buffer = ThreadSafeCircularBuffer[Int](10)
    val _ = buffer.enqueue(42)
    val result = buffer.dequeue()
    assertEquals(result, Some(42))
    assertEquals(buffer.size, 0)
    assert(buffer.isEmpty)
  }

  test("enqueue fails when buffer is full") {
    val buffer = ThreadSafeCircularBuffer[Int](2)
    assert(buffer.enqueue(1).isRight)
    assert(buffer.enqueue(2).isRight)
    val result = buffer.enqueue(3)
    assert(result.isLeft)
    assertEquals(result.left.getOrElse(""), "Buffer is full")
  }

  test("dequeue returns None when buffer is empty") {
    val buffer = ThreadSafeCircularBuffer[Int](10)
    assertEquals(buffer.dequeue(), None)
  }

  test("buffer wraps around correctly") {
    val buffer = ThreadSafeCircularBuffer[Int](3)
    // Fill buffer
    assert(buffer.enqueue(1).isRight)
    assert(buffer.enqueue(2).isRight)
    assert(buffer.enqueue(3).isRight)
    // Empty buffer
    assertEquals(buffer.dequeue(), Some(1))
    assertEquals(buffer.dequeue(), Some(2))
    assertEquals(buffer.dequeue(), Some(3))
    // Fill again to test wrapping
    assert(buffer.enqueue(4).isRight)
    assert(buffer.enqueue(5).isRight)
    assertEquals(buffer.dequeue(), Some(4))
    assertEquals(buffer.dequeue(), Some(5))
  }

  test("cannot construct buffer with zero or negative capacity") {
    val _ = intercept[AssertionError] {
      ThreadSafeCircularBuffer[Int](0)
    }
    val _ = intercept[AssertionError] {
      ThreadSafeCircularBuffer[Int](-1)
    }
  }

  test("concurrent enqueue operations are thread-safe") {
    import java.util.concurrent.Executors
    import scala.concurrent.{ExecutionContext, Future, Await}
    import scala.concurrent.duration.*

    val buffer = ThreadSafeCircularBuffer[Int](1000)
    val executor = Executors.newFixedThreadPool(10)
    implicit val ec: ExecutionContext = ExecutionContext.fromExecutor(executor)

    val futures = (1 to 1000).map { i =>
      Future {
        buffer.enqueue(i)
      }
    }

    val results = Await.result(Future.sequence(futures), 10.seconds)
    val successCount = results.count(_.isRight)

    assertEquals(buffer.size, successCount)
    assertEquals(
      successCount,
      1000
    ) // All should succeed since capacity is 1000

    executor.shutdown()
  }

  test("concurrent enqueue and dequeue operations") {
    import java.util.concurrent.Executors
    import scala.concurrent.{ExecutionContext, Future, Await}
    import scala.concurrent.duration.*

    val buffer = ThreadSafeCircularBuffer[Int](100)
    val executor = Executors.newFixedThreadPool(10)
    implicit val ec: ExecutionContext = ExecutionContext.fromExecutor(executor)

    // Fill buffer first
    (1 to 100).foreach(i => buffer.enqueue(i))

    // Then test concurrent operations
    val operations = (1 to 200).map { i =>
      Future {
        if (i % 2 == 0) buffer.enqueue(i) else buffer.dequeue()
      }
    }

    val results = Await.result(Future.sequence(operations), 10.seconds)

    // Should complete without deadlock
    assertEquals(results.size, 200)
    assert(buffer.size >= 0) // Size should be non-negative
    assert(buffer.size <= 100) // Size should not exceed capacity

    executor.shutdown()
  }

  test("high contention stress test") {
    import java.util.concurrent.Executors
    import scala.concurrent.{ExecutionContext, Future, Await}
    import scala.concurrent.duration.*

    val buffer = ThreadSafeCircularBuffer[Int](50)
    val executor = Executors.newFixedThreadPool(20)
    implicit val ec: ExecutionContext = ExecutionContext.fromExecutor(executor)

    val operations = (1 to 2000).map { i =>
      Future {
        if (i % 2 == 0) {
          buffer.enqueue(i)
        } else {
          buffer.dequeue()
        }
      }
    }

    val results = Await.result(Future.sequence(operations), 15.seconds)

    // Should complete without deadlock or corruption
    assertEquals(results.size, 2000)
    assert(buffer.size >= 0) // Size should be non-negative
    assert(buffer.size <= 50) // Size should not exceed capacity

    executor.shutdown()
  }
