class HashMapSuite extends munit.FunSuite:
  test("numerically equal keys share one entry across numeric types") {
    val hm = HashMap.empty[AnyVal, String]
    assertEquals(hm.put(1, "one"), None)
    assertEquals(hm.get(1.0), Some("one"))
    assert(hm.contains(1L))
    assertEquals(hm.put(1.0f, "updated"), Some("one"))
    assertEquals(hm.size, 1)
    assertEquals(hm.keySet, Set[AnyVal](1))
    assertEquals(hm.remove(1.0), Some("updated"))
    assert(hm.isEmpty)
  }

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

  test("primitive keys: remove does not create phantom key 0") {
    // Arrange
    val hm = HashMap.empty[Int, String]
    val _ = hm.put(5, "five")

    // Act
    val _ = hm.remove(5)

    // Assert - key 0 should not exist as a phantom entry
    assertEquals(
      hm.contains(0),
      false,
      "Phantom key 0 should not exist after removing key 5"
    )
    assertEquals(
      hm.get(0),
      None,
      "get(0) should return None, not a phantom value"
    )
    assertEquals(hm.size, 0, "Size should be 0 after removing the only entry")
  }

  test("primitive keys: basic operations work correctly") {
    // Arrange
    val hm = HashMap.empty[Int, String]

    // Act
    val _ = hm.put(1, "one")
    val _ = hm.put(2, "two")
    val _ = hm.put(0, "zero") // Key 0 specifically

    // Assert
    assertEquals(hm.get(0), Some("zero"))
    assertEquals(hm.get(1), Some("one"))
    assertEquals(hm.get(2), Some("two"))
    assertEquals(hm.size, 3)

    // Remove and verify
    val _ = hm.remove(1)
    assertEquals(hm.get(1), None)
    assertEquals(hm.get(0), Some("zero"), "Key 0 should still exist")
    assertEquals(hm.size, 2)
  }

  test("iterator yields all key-value pairs") {
    val hm = HashMap.empty[String, Int]
    val _ = hm.put("a", 1)
    val _ = hm.put("b", 2)
    val _ = hm.put("c", 3)

    val pairs = hm.iterator.toSet
    assertEquals(pairs, Set(("a", 1), ("b", 2), ("c", 3)))
  }

  test("iterator on empty map yields nothing") {
    val hm = HashMap.empty[String, Int]
    assert(!hm.iterator.hasNext)
    assertEquals(hm.iterator.toList, List.empty)
  }

  test("remove from near-capacity collision cluster preserves all entries") {
    case class Collider(x: Int):
      override def hashCode(): Int = 7

    val hm = HashMap[Collider, Int](initialCapacity = 8, loadFactor = 0.75f)
    // Insert 5 entries all hashing to same bucket in a capacity-8 map (threshold = 6)
    for i <- 0 until 5 do { val _ = hm.put(Collider(i), i) }
    // Remove first entry — rehashCluster must re-insert remaining 4
    // If rebalance fires mid-rehash, entries could be lost without the fix
    val _ = hm.remove(Collider(0))
    assertEquals(hm.size, 4)
    for i <- 1 until 5 do
      assertEquals(
        hm.get(Collider(i)),
        Some(i),
        s"Lost Collider($i) after remove"
      )
  }

  test("null key throws IllegalArgumentException") {
    val hm = HashMap.empty[String, Int]
    interceptMessage[IllegalArgumentException](
      "requirement failed: null keys are not supported"
    ) {
      hm.put(null, 1)
    }
    interceptMessage[IllegalArgumentException](
      "requirement failed: null keys are not supported"
    ) {
      hm.get(null)
    }
  }

  test("iterator throws NoSuchElementException when exhausted") {
    val hm = HashMap.empty[String, Int]
    val _ = hm.put("a", 1)
    val it = hm.iterator
    val _ = it.next()
    intercept[NoSuchElementException] {
      it.next()
    }
  }
