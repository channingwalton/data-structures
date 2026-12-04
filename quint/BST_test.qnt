// -*- mode: Bluespec; -*-
/// Scenario tests for BST.qnt. They follow src/test/scala/BSTSuite.scala.
module BST_test {
  import BST(KEYS = 1.to(5), VALUES = Set(10, 20)).* from "./BST"

  run emptyBSTHasNoEntriesTest =
    init.expect(implSearch(bst, 1) == None)

  run insertAndSearchSingleEntryTest =
    init
      .then(insert(1, 10))
      .expect(implSearch(bst, 1) == Some(10))

  run searchForAbsentKeyReturnsNoneTest =
    init
      .then(insert(1, 10))
      .expect(implSearch(bst, 2) == None)

  run insertExistingKeyReplacesValueTest =
    init
      .then(insert(3, 10))
      .then(insert(1, 10))
      .then(insert(3, 20))
      .expect(and {
        bst == Map(List() -> { key: 3, value: 20 }, List(L) -> { key: 1, value: 10 }),
        implSearch(bst, 3) == Some(20),
      })

  /// Sorted inserts make a chain of right children.
  run sortedInsertsMakeAChainTest =
    init
      .then(5.reps(i => insert(i + 1, 10)))
      .expect(longestPath(bst) == 4 and bst.keys().contains(List(R, R, R, R)))
}
