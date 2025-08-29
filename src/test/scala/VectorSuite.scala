class VectorSuite extends munit.FunSuite {
  test("empty vector") {
    val v = Vector.empty[Int]
    assert(v.isEmpty)
    assert(v.size == 0)
  }


  test("append multiple elements") {
    val v = Vector
      .empty[Int]
      .append(1)
      .append(2)
      .append(3)
    assert(v.size == 3)
    assert(v.get(0).contains(1))
    assert(v.get(1).contains(2))
    assert(v.get(2).contains(3))
  }

  test("prepend multiple elements") {
    val v = Vector
      .empty[Int]
      .prepend(1)
      .prepend(2)
      .prepend(3)
    assert(v.size == 3)
    assert(v.get(0).contains(3))
    assert(v.get(1).contains(2))
    assert(v.get(2).contains(1))
  }

  test("mix append and prepend") {
    val v = Vector
      .empty[Int]
      .append(2)
      .prepend(1)
      .append(3)
      .prepend(0)
    assert(v.size == 4)
    assert(v.get(0).contains(0))
    assert(v.get(1).contains(1))
    assert(v.get(2).contains(2))
    assert(v.get(3).contains(3))
  }

  test("immutability - operations create new vectors") {
    val original = Vector.empty[Int].append(1).append(2)
    val afterAppend = original.append(3)
    val afterPrepend = original.prepend(0)
    
    assert(original.size == 2)
    assert(original.get(0).contains(1))
    assert(original.get(1).contains(2))
    
    assert(afterAppend.size == 3)
    assert(afterAppend.get(2).contains(3))
    
    assert(afterPrepend.size == 3)
    assert(afterPrepend.get(0).contains(0))
    assert(afterPrepend.get(1).contains(1))
  }

  test("prepend array shifting edge cases") {
    val v1 = (1 to 7).foldLeft(Vector.empty[Int])((acc, i) => acc.append(i))
    val v2 = v1.prepend(0)
    assert(v2.size == 8)
    assert(v2.get(0).contains(0))
    assert(v2.get(1).contains(1))
    assert(v2.get(7).contains(7))

    val v3 = (1 to 8).foldLeft(Vector.empty[Int])((acc, i) => acc.append(i))
    val v4 = v3.prepend(0)
    assert(v4.size == 9)
    assert(v4.get(0).contains(0))
    assert(v4.get(1).contains(1))
    assert(v4.get(8).contains(8))
  }

  test("get boundary conditions") {
    val empty = Vector.empty[Int]
    assert(empty.get(0).isEmpty)
    
    val single = Vector.empty[Int].append(42)
    assert(single.get(-1).isEmpty)
    assert(single.get(0).contains(42))
    assert(single.get(1).isEmpty)
    assert(single.get(10).isEmpty)
  }

  test("capacity growth - many appends should be efficient") {
    val startTime = System.nanoTime()
    val v = (1 to 1000).foldLeft(Vector.empty[Int])((acc, i) => acc.append(i))
    val endTime = System.nanoTime()

    assert(v.size == 1000)
    assert(v.get(0).contains(1))
    assert(v.get(999).contains(1000))

    val durationMs = (endTime - startTime) / 1000000.0
    assert(
      durationMs < 100,
      s"1000 appends took ${durationMs}ms - should be much faster with capacity management"
    )
  }

  test("capacity growth boundaries") {
    val v1 = (1 to 8).foldLeft(Vector.empty[Int])((acc, i) => acc.append(i))
    assert(v1.size == 8)
    assert(v1.get(0).contains(1))
    assert(v1.get(7).contains(8))

    val v2 = v1.append(9)
    assert(v2.size == 9)
    assert(v2.get(8).contains(9))

    val v3 = (1 to 16).foldLeft(Vector.empty[Int])((acc, i) => acc.append(i))
    assert(v3.size == 16)
    
    val v4 = v3.append(17)
    assert(v4.size == 17)
    assert(v4.get(16).contains(17))
  }

  test("capacity growth - many operations should be efficient") {
    val startTime = System.nanoTime()
    val v = (1 to 1000).foldLeft(Vector.empty[Int])((acc, i) => acc.append(i))
    val endTime = System.nanoTime()

    assert(v.size == 1000)
    assert(v.get(0).contains(1))
    assert(v.get(999).contains(1000))

    val durationMs = (endTime - startTime) / 1000000.0
    assert(
      durationMs < 100,
      s"1000 appends took ${durationMs}ms - should be much faster with capacity management"
    )
  }
}
