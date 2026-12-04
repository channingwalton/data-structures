// -*- mode: Bluespec; -*-
/// Scenario tests for Tree.qnt. They follow src/test/scala/TreeSuite.scala.
module Tree_test {
  import Tree(VALUES = Set(1, 2, 3), MAX_DEPTH = 4).* from "./Tree"

  /// `Leaf(v)`. The `init` of the spec picks v at random.
  action initLeaf(v: int): bool = all {
    tree' = Map(List() -> v),
    lastOp' = NoOp,
  }

  /// `Branch(2, Leaf(1), Leaf(3))`
  pure val simpleBranch: TreeRep = Map(List() -> 2, List(L) -> 1, List(R) -> 3)

  /// `Branch(4, Branch(2, Leaf(1), Leaf(3)), Leaf(5))`
  pure val complexTree: TreeRep =
    Map(List() -> 4, List(L) -> 2, List(L, L) -> 1, List(L, R) -> 3, List(R) -> 5)

  run maxDepthOfLeafTest = assert(depth(Map(List() -> 1)) == 1)

  run traversalsOfLeafTest = all {
    assert(inOrder(Map(List() -> 1)) == List(1)),
    assert(preOrder(Map(List() -> 1)) == List(1)),
    assert(postOrder(Map(List() -> 1)) == List(1)),
  }

  run traversalsOfSimpleBranchTest = all {
    assert(inOrder(simpleBranch) == List(1, 2, 3)),
    assert(preOrder(simpleBranch) == List(2, 1, 3)),
    assert(postOrder(simpleBranch) == List(1, 3, 2)),
  }

  run traversalsOfComplexTreeTest = all {
    assert(inOrder(complexTree) == List(1, 2, 3, 4, 5)),
    assert(preOrder(complexTree) == List(4, 2, 1, 3, 5)),
    assert(postOrder(complexTree) == List(1, 3, 2, 5, 4)),
    assert(depth(complexTree) == 3),
  }

  run mapOnBranchTransformsAllValuesTest =
    assert(mapTree(simpleBranch, Double) == Map(List() -> 4, List(L) -> 2, List(R) -> 6))

  /// `expand` builds the complex tree from a leaf.
  run expandBuildsComplexTreeTest =
    initLeaf(4)
      .then(expand(List(), 2, 5))
      .then(expand(List(L), 1, 3))
      .expect(tree == complexTree)

  /// `expand` cannot grow the tree past MAX_DEPTH.
  run expandStopsAtMaxDepthTest =
    initLeaf(1)
      .then(expand(List(), 1, 1))
      .then(expand(List(L), 1, 1))
      .then(expand(List(L, L), 1, 1))
      .expect(depth(tree) == MAX_DEPTH)
      .then(expand(List(L, L, L), 1, 1).fail())
}
