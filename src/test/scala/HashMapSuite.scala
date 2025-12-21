class HashMapSuite extends munit.FunSuite:
  test("ops") {
    val hm = HashMap.empty[String, Int]
    assert(hm.isEmpty)
    assert(hm.size == 0)
    assert(hm.get("a").isEmpty)

    hm.put("a", 1)
    hm.put("B", 2)
    assert(!hm.isEmpty)
    assert(hm.size == 2)
    assert(hm.get("a").contains(1))
    assert(hm.get("B").contains(2))
    assert(hm.get("""c""").isEmpty)

    hm.remove("a")

    assert(hm.get("""a""").isEmpty)

    assert(hm.size == 1)
    assert(hm.get("B").contains(2))

    assert(hm.keySet == Set("B"), s"Expected Set(B), got ${hm.keySet}")
  }

  test("keys with same hashcode") {
    case class Foo(x: Int):
      override def hashCode(): Int = 42

    val hm = HashMap.empty[Foo, String]

    hm.put(Foo(1), "a")
    hm.put(Foo(2), "b")

    assert(hm.get(Foo(1)).contains("a"))
    assert(hm.get(Foo(2)).contains("b"))
  }

  test("test rebalance") {
    val hm = HashMap.empty[String, Int]
    for i <- 0 until 100 do hm.put(i.toString, i)
    assert(hm.size == 100)
    for i <- 0 until 100 do assert(hm.get(i.toString).contains(i), s"i = $i")
  }

  test("put updates existing key") {
    val hm = HashMap.empty[String, Int]
    hm.put("a", 1)
    hm.put("a", 2)
    assert(hm.size == 1)
    assert(hm.get("a").contains(2))
  }
