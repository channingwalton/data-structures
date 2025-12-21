class HashMapSuite extends munit.FunSuite:
  test("ops") {
    val hm = HashMap.empty[String, Int]
    assert(hm.isEmpty)
    assert(hm.size == 0)
    assert(hm.get("a").isEmpty)

    val _ = hm.put("a", 1)
    val _ = hm.put("B", 2)
    assert(!hm.isEmpty)
    assert(hm.size == 2)
    assert(hm.get("a").contains(1))
    assert(hm.get("B").contains(2))
    assert(hm.get("""c""").isEmpty)

    val _ = hm.remove("a")

    assert(hm.get("""a""").isEmpty)

    assert(hm.size == 1)
    assert(hm.get("B").contains(2))

    assert(hm.keySet == Set("B"), s"Expected Set(B), got ${hm.keySet}")
  }

  test("keys with same hashcode") {
    case class Foo(x: Int):
      override def hashCode(): Int = 42

    val hm = HashMap.empty[Foo, String]

    val _ = hm.put(Foo(1), "a")
    val _ = hm.put(Foo(2), "b")

    assert(hm.get(Foo(1)).contains("a"))
    assert(hm.get(Foo(2)).contains("b"))
  }

  test("test rebalance") {
    val hm = HashMap.empty[String, Int]
    for i <- 0 until 100 do { val _ = hm.put(i.toString, i) }
    assert(hm.size == 100)
    for i <- 0 until 100 do assert(hm.get(i.toString).contains(i), s"i = $i")
  }

  test("put updates existing key") {
    val hm = HashMap.empty[String, Int]
    val _ = hm.put("a", 1)
    val _ = hm.put("a", 2)
    assert(hm.size == 1)
    assert(hm.get("a").contains(2))
  }

  test("remove uses correct hash calculation") {
    val hm = HashMap.empty[String, Int]
    val _ = hm.put("key", 42)
    assertEquals(hm.size, 1)
    val _ = hm.remove("key")
    assertEquals(hm.size, 0)
    assertEquals(hm.get("key"), None)
  }

  test("get non-existent key returns None") {
    case class Collider(x: Int):
      override def hashCode(): Int = 1

    val hm = HashMap[Collider, String](initialCapacity = 4, loadFactor = 0.9f)
    val _ = hm.put(Collider(1), "a")
    val _ = hm.put(Collider(2), "b")
    val _ = hm.put(Collider(3), "c")
    // Key doesn't exist but hashes to same bucket - should not hang
    assertEquals(hm.get(Collider(99)), None)
  }

  test("remove non-existent key completes without error") {
    case class Collider(x: Int):
      override def hashCode(): Int = 1

    val hm = HashMap[Collider, String](initialCapacity = 4, loadFactor = 0.9f)
    val _ = hm.put(Collider(1), "a")
    val _ = hm.put(Collider(2), "b")
    // Remove key that doesn't exist - should not hang or throw
    val _ = hm.remove(Collider(99))
    assertEquals(hm.size, 2)
  }

  test("get after remove with collision still finds key") {
    case class Collider(x: Int):
      override def hashCode(): Int = 42

    val hm = HashMap.empty[Collider, String]
    val _ = hm.put(Collider(1), "a")
    val _ = hm.put(Collider(2), "b") // Probes to next slot due to collision
    val _ = hm.remove(Collider(1)) // Leaves hole in probe chain
    // Should still find Collider(2) even though Collider(1) was removed
    assertEquals(hm.get(Collider(2)), Some("b"))
  }

  test("cannot create with zero capacity") {
    interceptMessage[IllegalArgumentException](
      "requirement failed: capacity must be positive"
    ) {
      HashMap[String, Int](initialCapacity = 0)
    }
  }

  test("cannot create with negative capacity") {
    interceptMessage[IllegalArgumentException](
      "requirement failed: capacity must be positive"
    ) {
      HashMap[String, Int](initialCapacity = -5)
    }
  }

  test("cannot create with loadFactor zero") {
    interceptMessage[IllegalArgumentException](
      "requirement failed: loadFactor must be in (0, 1)"
    ) {
      HashMap[String, Int](loadFactor = 0f)
    }
  }

  test("cannot create with loadFactor one") {
    interceptMessage[IllegalArgumentException](
      "requirement failed: loadFactor must be in (0, 1)"
    ) {
      HashMap[String, Int](loadFactor = 1f)
    }
  }

  test("cannot create with negative loadFactor") {
    interceptMessage[IllegalArgumentException](
      "requirement failed: loadFactor must be in (0, 1)"
    ) {
      HashMap[String, Int](loadFactor = -0.5f)
    }
  }

  test("put returns previous value") {
    val hm = HashMap.empty[String, Int]
    assertEquals(hm.put("a", 1), None)
    assertEquals(hm.put("a", 2), Some(1))
    assertEquals(hm.put("b", 3), None)
  }

  test("remove returns removed value") {
    val hm = HashMap.empty[String, Int]
    val _ = hm.put("a", 1)
    assertEquals(hm.remove("a"), Some(1))
    assertEquals(hm.remove("a"), None)
    assertEquals(hm.remove("nonexistent"), None)
  }

  test("contains returns true for existing keys") {
    val hm = HashMap.empty[String, Int]
    val _ = hm.put("a", 1)
    assert(hm.contains("a"))
    assert(!hm.contains("b"))
    val _ = hm.remove("a")
    assert(!hm.contains("a"))
  }
