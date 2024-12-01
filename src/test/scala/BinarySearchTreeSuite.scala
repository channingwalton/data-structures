import munit.FunSuite

class BinarySearchTreeSuite extends FunSuite {

  test("insert and find elements in BinarySearchTree") {
    val tree = EmptyTree
      .insert(5)
      .insert(3)
      .insert(7)
      .insert(1)
      .insert(4)
      .insert(6)
      .insert(8)

    assert(tree.find(5), "Tree should contain 5")
    assert(tree.find(3), "Tree should contain 3")
    assert(tree.find(7), "Tree should contain 7")
    assert(tree.find(1), "Tree should contain 1")
    assert(tree.find(4), "Tree should contain 4")
    assert(tree.find(6), "Tree should contain 6")
    assert(tree.find(8), "Tree should contain 8")
    assert(!tree.find(0), "Tree should not contain 0")
    assert(!tree.find(9), "Tree should not contain 9")
  }

  test("find in an empty BinarySearchTree") {
    val emptyTree = EmptyTree
    assert(!emptyTree.find(1), "Empty tree should not contain any elements")
  }
}
