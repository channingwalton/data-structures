class HashMapSuite extends munit.FunSuite:
  test("ops") {
    val hm = HashMap.empty[String, Int]
    assert(hm.isEmpty)
    assert(hm.size == 0)
    assert(hm.get("a") == None)

    hm.put("a", 1)
    hm.put("B", 2)
    assert(hm.isEmpty == false)
    assert(hm.size == 2)
    assert(hm.get("a") == Some(1))
    assert(hm.get("B") == Some(2))
    assert(hm.get("c") == None)

    hm.remove("a")

    assert(hm.get("a") == None)

    assert(hm.size == 1)
    assert(hm.get("B") == Some(2))

    assert(hm.keySet == Set("B"), s"Expected Set(B), got ${hm.keySet}")
  }

  test("keys with same hashcode") {
    case class Foo(val x: Int):
      override def hashCode(): Int = 42

    val hm = HashMap.empty[Foo, String]

    hm.put(Foo(1), "a")
    hm.put(Foo(2), "b")

    assert(hm.get(Foo(1)) == Some("a"))
    assert(hm.get(Foo(2)) == Some("b"))
  }

  test("test rebalance") {
    val hm = HashMap.empty[String, Int]
    for i <- 0 until 100 do hm.put(i.toString, i)
    assert(hm.size == 100)
    for i <- 0 until 100 do assert(hm.get(i.toString) == Some(i), s"i = $i")
  }
