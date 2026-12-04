// -*- mode: Bluespec; -*-
/// Scenario tests for HashMap.qnt. They follow src/test/scala/HashMapSuite.scala.
module HashMap_test {
  import HashMap(
    KEYS = Set(0, 3, 4, 7, 8, 15),
    VALUES = Set(10, 20),
    INITIAL_CAPACITY = 2,
    LOAD_FACTOR_NUM = 3,
    LOAD_FACTOR_DEN = 4,
  ).* from "./HashMap"

  /// The constructor requires capacity > 0 and 0 < loadFactor < 1.
  run constructorAssumptionsTest = all {
    assert(INITIAL_CAPACITY > 0),
    assert(0 < LOAD_FACTOR_NUM and LOAD_FACTOR_NUM < LOAD_FACTOR_DEN),
  }

  /// `index(k)` is `k % capacity` only for 0 <= k < 65536.
  run keysAreSmallTest = assert(KEYS.forall(k => 0 <= k and k < 65536))

  /// A resize never starts a second resize, so the model can re-insert
  /// without the recursive call to `rebalance`.
  run noNestedResizeTest = assert(LOAD_FACTOR_DEN <= INITIAL_CAPACITY * LOAD_FACTOR_NUM)

  run opsTest =
    init
      .then(putAction(0, 10))
      .then(putAction(3, 20))
      .expect(implGet(table, 0) == Some(10) and implGet(table, 3) == Some(20))
      .then(removeAction(0))
      .expect(implGet(table, 0) == None and table.entries == 1)

  /// The third entry reaches the load factor at capacity 4, so the table grows
  /// to 8. Keys 0 and 8 still have the same home slot there.
  run keysWithSameHomeSlotTest =
    init
      .then(putAction(0, 10))
      .then(putAction(4, 20))
      .then(putAction(8, 10))
      .expect(and {
        table.capacity == 8,
        implGet(table, 0) == Some(10),
        implGet(table, 4) == Some(20),
        implGet(table, 8) == Some(10),
        probeChainsUnbroken,
      })

  /// With capacity 2 and load factor 3/4, the second entry starts a resize.
  run rebalanceTest =
    init
      .then(putAction(0, 10))
      .expect(table.capacity == 2)
      .then(putAction(3, 10))
      .expect(table.capacity == 4 and table.entries == 2)

  run putUpdatesExistingKeyTest =
    init
      .then(putAction(7, 10))
      .then(putAction(7, 20))
      .expect(and {
        lastCall == PutCall({ key: 7, impl: Some(10), spec: Some(10) }),
        implGet(table, 7) == Some(20),
        table.entries == 1,
      })

  run removeNonExistentKeyTest =
    init
      .then(putAction(0, 10))
      .then(removeAction(4))
      .expect(lastCall == RemoveCall({ key: 4, impl: None, spec: None, reinserted: 0 }) and table.entries == 1)

  /// Removing the first key of a chain must not hide the keys after it.
  run getAfterRemoveWithCollisionTest =
    init
      .then(putAction(0, 10))
      .then(putAction(4, 20))
      .then(putAction(8, 10))
      .then(removeAction(0))
      .expect(and {
        implGet(table, 4) == Some(20),
        implGet(table, 8) == Some(10),
        probeChainsUnbroken,
      })

  /// At capacity 8, key 7 is in slot 7 and the cluster wraps to slots 0 to 2
  /// (keys 0, 15 and 8). Removing 7 re-inserts all three.
  run removeFromWrappingClusterTest =
    init
      .then(putAction(7, 10))
      .then(putAction(15, 10))
      .then(putAction(0, 10))
      .then(putAction(8, 10))
      .expect(table.capacity == 8 and chainWraps)
      .then(removeAction(7))
      .expect(and {
        lastCall == RemoveCall({ key: 7, impl: Some(10), spec: Some(10), reinserted: 3 }),
        implGet(table, 15) == Some(10),
        implGet(table, 0) == Some(10),
        implGet(table, 8) == Some(10),
        probeChainsUnbroken,
        abstraction,
      })
}
