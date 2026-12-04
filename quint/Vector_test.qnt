// -*- mode: Bluespec; -*-
/// Scenario tests for Vector.qnt. They follow src/test/scala/VectorSuite.scala.
module Vector_test {
  import Vector(VALUES = Set(1, 2, 3), MAX_INITIAL_ARRAY = 3).* from "./Vector"

  /// `Vector.empty`. The `init` of the spec can also pick the constructor.
  action initEmpty = all {
    vec' = emptyVec,
    model' = List(),
    lastOp' = NoOp,
  }

  /// `Vector(elements, actualSize)`
  action initWith(elements: List[int], actualSize: int): bool = all {
    vec' = construct(elements, actualSize),
    model' = elements.slice(0, actualSize),
    lastOp' = NoOp,
  }

  run emptyVectorTest =
    initEmpty.expect(vec.actualSize == 0 and capacity(vec) == 8 and implGet(vec, 0) == None)

  run appendMultipleElementsTest =
    initEmpty
      .then(appendAction(1))
      .then(appendAction(2))
      .then(appendAction(3))
      .expect(implIterator(vec) == List(1, 2, 3))

  run prependMultipleElementsTest =
    initEmpty
      .then(prependAction(1))
      .then(prependAction(2))
      .then(prependAction(3))
      .expect(implIterator(vec) == List(3, 2, 1))

  run getBoundaryConditionsTest =
    initEmpty
      .then(appendAction(42))
      .expect(and {
        implGet(vec, -1) == None,
        implGet(vec, 0) == Some(42),
        implGet(vec, 1) == None,
        implGet(vec, 10) == None,
      })

  /// The ninth append doubles the capacity from 8 to 16.
  run capacityGrowthBoundariesTest =
    initEmpty
      .then(8.reps(i => appendAction(i + 1)))
      .expect(vec.actualSize == 8 and capacity(vec) == 8)
      .then(appendAction(9))
      .expect(vec.actualSize == 9 and capacity(vec) == 16 and implGet(vec, 8) == Some(9))

  /// The prepend on a full array of 8 shifts every element into a new array of 16.
  run prependOnFullArrayTest =
    initEmpty
      .then(8.reps(i => appendAction(i + 1)))
      .then(prependAction(0))
      .expect(and {
        capacity(vec) == 16,
        implGet(vec, 0) == Some(0),
        implGet(vec, 1) == Some(1),
        implGet(vec, 8) == Some(8),
      })

  /// A backing array of length 0 grows to the minimum of 8.
  run appendToZeroLengthArrayTest =
    initWith(List(), 0)
      .then(appendAction(5))
      .expect(capacity(vec) == 8 and implIterator(vec) == List(5))

  run mapTransformsEachElementTest =
    initWith(List(1, 2, 3), 3)
      .then(mapAction(Double))
      .expect(implIterator(vec) == List(2, 4, 6) and capacity(vec) == 3)

  run filterKeepsMatchingElementsTest =
    initWith(List(1, 2, 3, 4), 4)
      .then(filterAction(IsEven))
      .expect(implIterator(vec) == List(2, 4) and capacity(vec) == 2)

  run filterWithNoMatchesTest =
    initWith(List(1, 3), 2)
      .then(filterAction(IsEven))
      .expect(vec.actualSize == 0 and capacity(vec) == 0)

  run foldLeftRespectsLeftToRightOrderTest =
    assert(implFoldLeft(construct(List(1, 2, 3), 3), 0, (acc, a) => acc * 10 + a) == 123)
}
