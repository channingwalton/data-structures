class BSTSuite extends munit.FunSuite:

  test("empty BST has no entries") {
    val bst = BST.empty[Int, String]
    assertEquals(bst.search(1), None)
  }

  test("insert and search single entry") {
    val bst = BST.empty[Int, String].insert(1, "one")
    assertEquals(bst.search(1), Some("one"))
  }

  test("search for absent key returns None") {
    val bst = BST.empty[Int, String].insert(1, "one")
    assertEquals(bst.search(2), None)
  }
