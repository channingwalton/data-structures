class VectorSuite extends munit.FunSuite {
  test("iterator rejects next on empty and exhausted vectors") {
    val vectors = List(
      Vector.empty[Int],
      Vector.empty[Int].append(42),
      Vector(Array(42), 1)
    )
    vectors.foreach { vector =>
      val it = vector.iterator
      assertEquals(
        it.toList,
        (0 until vector.size).map(vector.get(_).get).toList
      )
      assert(!it.hasNext)
      val _ = intercept[NoSuchElementException](it.next())
      assert(!it.hasNext)
      intercept[NoSuchElementException](it.next())
    }
  }

  test("construction rejects sizes outside the backing array") {
    val _ = intercept[IllegalArgumentException](Vector(Array(1), -1))
    intercept[IllegalArgumentException](new Vector(Array(1), 2))
  }

  test("construction preserves values when the supplied array changes") {
    val input = Array(1, 2)
    val fromFactory = Vector(input, 2)
    val fromConstructor = new Vector(input, 2)
    input(0) = 99
    assertEquals(fromFactory.iterator.toList, List(1, 2))
    assertEquals(fromConstructor.iterator.toList, List(1, 2))
  }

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

  test("map transforms each element") {
    val v = Vector.empty[Int].append(1).append(2).append(3)
    val doubled = v.map(_ * 2)
    assert(doubled.size == 3)
    assert(doubled.get(0).contains(2))
    assert(doubled.get(1).contains(4))
    assert(doubled.get(2).contains(6))
  }

  test("map on empty vector returns empty vector") {
    val v = Vector.empty[Int]
    val result = v.map(_ * 2)
    assert(result.isEmpty)
    assert(result.size == 0)
  }

  test("map changes element type") {
    val v = Vector.empty[Int].append(1).append(2).append(3)
    val strings = v.map(_.toString)
    assert(strings.size == 3)
    assert(strings.get(0).contains("1"))
    assert(strings.get(1).contains("2"))
    assert(strings.get(2).contains("3"))
  }

  test("foldLeft aggregates elements from left to right") {
    val v = Vector.empty[Int].append(1).append(2).append(3).append(4)
    val sum = v.foldLeft(0)(_ + _)
    assert(sum == 10)
  }

  test("foldLeft on empty vector returns initial value") {
    val v = Vector.empty[Int]
    val result = v.foldLeft(42)(_ + _)
    assert(result == 42)
  }

  test("foldLeft respects left-to-right order") {
    val v = Vector.empty[String].append("a").append("b").append("c")
    val result = v.foldLeft("")(_ + _)
    assert(result == "abc")
  }

  test("filter keeps matching elements") {
    val v = Vector.empty[Int].append(1).append(2).append(3).append(4).append(5)
    val evens = v.filter(_ % 2 == 0)
    assert(evens.size == 2)
    assert(evens.get(0).contains(2))
    assert(evens.get(1).contains(4))
  }

  test("filter on empty vector returns empty vector") {
    val v = Vector.empty[Int]
    val result = v.filter(_ > 0)
    assert(result.isEmpty)
  }

  test("filter with no matches returns empty vector") {
    val v = Vector.empty[Int].append(1).append(2).append(3)
    val result = v.filter(_ > 10)
    assert(result.isEmpty)
  }

  test("filter with all matches returns equivalent vector") {
    val v = Vector.empty[Int].append(1).append(2).append(3)
    val result = v.filter(_ > 0)
    assert(result.size == 3)
    assert(result.get(0).contains(1))
    assert(result.get(1).contains(2))
    assert(result.get(2).contains(3))
  }

  test("iterator on empty vector has no elements") {
    val v = Vector.empty[Int]
    val it = v.iterator
    assert(!it.hasNext)
  }

  test("iterator yields elements in order") {
    val v = Vector.empty[Int].append(1).append(2).append(3)
    val it = v.iterator
    assert(it.hasNext)
    assert(it.next() == 1)
    assert(it.hasNext)
    assert(it.next() == 2)
    assert(it.hasNext)
    assert(it.next() == 3)
    assert(!it.hasNext)
  }

  test("iterator works with for-comprehension") {
    val v = Vector.empty[Int].append(1).append(2).append(3)
    var sum = 0
    for (x <- v.iterator) sum += x
    assert(sum == 6)
  }

  test("iterator is single-use") {
    val v = Vector.empty[Int].append(1).append(2)
    val it = v.iterator
    assert(it.next() == 1)
    assert(it.next() == 2)
    assert(!it.hasNext)
    // Second iteration requires new iterator
    val it2 = v.iterator
    assert(it2.hasNext)
    assert(it2.next() == 1)
  }
}
