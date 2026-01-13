class LinkedListSuite extends munit.FunSuite {
  test("create, append, head") {
    val ll = LLNil
    assert(ll.headOption.isEmpty)
    val appended = "hi" :: ll
    assert(appended.headOption.contains("hi"))
  }
  test("tail of empty list") {
    assert(LLNil.tail == LLNil)
  }

  test("tail of non-empty list") {
    assert(("hi" :: "bye" :: LLNil).tail == "bye" :: LLNil)
  }

  test("foldLeft") {
    val ll = "hi" :: "bye" :: LLNil
    val result = ll.foldLeft("")((acc, s) => acc + s)
    assert(result == "hibye")
  }

  test("foldLeft with empty list") {
    val ll = LLNil
    val result = ll.foldLeft("")((acc, s) => acc + s)
    assert(result == "")
  }

  test("iterator on empty list has no elements") {
    val ll: LL[Int] = LLNil
    val it = ll.iterator
    assert(!it.hasNext)
  }

  test("iterator yields elements from head to tail") {
    val ll = 1 :: 2 :: 3 :: LLNil
    val it = ll.iterator
    assert(it.hasNext)
    assert(it.next() == 1)
    assert(it.hasNext)
    assert(it.next() == 2)
    assert(it.hasNext)
    assert(it.next() == 3)
    assert(!it.hasNext)
  }

  test("iterator works with for-comprehension") {
    val ll = 1 :: 2 :: 3 :: LLNil
    var sum = 0
    for (x <- ll.iterator) sum += x
    assert(sum == 6)
  }

  test("iterator is single-use") {
    val ll = 1 :: 2 :: LLNil
    val it = ll.iterator
    assert(it.next() == 1)
    assert(it.next() == 2)
    assert(!it.hasNext)
    // Second iteration requires new iterator
    val it2 = ll.iterator
    assert(it2.hasNext)
    assert(it2.next() == 1)
  }
}
