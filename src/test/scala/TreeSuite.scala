class TreeSuite extends munit.FunSuite {

  test("max depth of leaf") {
    assertEquals(Leaf("a").depth, 1)
  }

  test("max depth of deep tree") {
    val tree =
      Branch(1, Branch(2, Leaf(3), Leaf(7)), Leaf(8))
    assertEquals(tree.depth, 3)
  }

  test("in order traversal") {
    val tree =
      Branch(1, Branch(2, Leaf(3), Leaf(7)), Leaf(8))
    assertEquals(tree.inOrder, List(3, 2, 7, 1, 8))
  }
}
