import munit.FunSuite

class TreeSuite extends FunSuite {

  test("max depth of leaf") {
    assertEquals(Leaf("a").depth, 1)
  }

  test("inOrder traversal of a leaf") {
    val leaf = Leaf(1)
    assertEquals(leaf.inOrder, List(1))
  }

  test("inOrder traversal of a simple branch") {
    val branch = Branch(2, Leaf(1), Leaf(3))
    assertEquals(branch.inOrder, List(1, 2, 3))
  }

  test("inOrder traversal of a more complex tree") {
    val tree = Branch(4, Branch(2, Leaf(1), Leaf(3)), Leaf(5))
    assertEquals(tree.inOrder, List(1, 2, 3, 4, 5))
  }

  test("preOrder traversal of a leaf") {
    val leaf = Leaf(1)
    assertEquals(leaf.preOrder, List(1))
  }

  test("preOrder traversal of a simple branch") {
    val branch = Branch(2, Leaf(1), Leaf(3))
    assertEquals(branch.preOrder, List(2, 1, 3))
  }

  test("preOrder traversal of a more complex tree") {
    val tree = Branch(4, Branch(2, Leaf(1), Leaf(3)), Leaf(5))
    assertEquals(tree.preOrder, List(4, 2, 1, 3, 5))
  }

  test("postOrder traversal of a leaf") {
    val leaf = Leaf(1)
    assertEquals(leaf.postOrder, List(1))
  }

  test("postOrder traversal of a simple branch") {
    val branch = Branch(2, Leaf(1), Leaf(3))
    assertEquals(branch.postOrder, List(1, 3, 2))
  }

  test("postOrder traversal of a more complex tree") {
    val tree = Branch(4, Branch(2, Leaf(1), Leaf(3)), Leaf(5))
    assertEquals(tree.postOrder, List(1, 3, 2, 5, 4))
  }

  test("map on a leaf transforms the value") {
    val leaf = Leaf(5)
    assertEquals(leaf.map(_ * 2), Leaf(10))
  }

  test("map on a branch transforms all values") {
    val tree = Branch(2, Leaf(1), Leaf(3))
    assertEquals(tree.map(_ * 10), Branch(20, Leaf(10), Leaf(30)))
  }

}
