// -*- mode: Bluespec; -*-
/// Scenario tests for LinkedList.qnt. They follow src/test/scala/LinkedListSuite.scala.
module LinkedList_test {
  import LinkedList(VALUES = Set(1, 2, 3)).* from "./LinkedList"
  import LinkedListOps.* from "./LinkedList"

  run createAppendHeadTest =
    init
      .then(consAction(1))
      .then(consAction(2))
      .expect(llHeadOption(ll) == Some(2))

  run tailOfEmptyListTest =
    init
      .then(tailAction)
      .expect(ll == List())

  run tailOfNonEmptyListTest =
    init
      .then(consAction(1))
      .then(consAction(2))
      .then(tailAction)
      .expect(ll == List(1))

  run foldLeftTest = assert(llFoldLeft(List(1, 2, 3), 0, (acc, a) => acc + a) == 6)

  run foldLeftWithEmptyListTest = assert(llFoldLeft(List(), 7, (acc, a) => acc + a) == 7)

  run iteratorOnEmptyListHasNoElementsTest = assert(llIteratorElements(List()) == List())

  run iteratorYieldsElementsFromHeadToTailTest =
    assert(llIteratorElements(llCons(3, llCons(2, llCons(1, List())))) == List(3, 2, 1))
}
