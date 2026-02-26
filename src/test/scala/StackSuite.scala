class StackSuite extends munit.FunSuite:
  test("push and pop") {
    val stack = Stack[String]().push("A").push("B").push("C")
    assert(stack.peek.contains("C"))
    assert(stack.pop.contains("C"))
    assert(stack.peek.contains("B"))
  }

  test("isEmpty") {
    val stack = Stack[String]().push("A")
    assert(!stack.isEmpty)
    assert(stack.pop.nonEmpty)
    assert(stack.isEmpty)
  }

  test("size") {
    val stack = Stack[String]().push("A").push("B").push("C")
    assert(stack.size == 3)
    assert(stack.pop.nonEmpty)
    assert(stack.size == 2)
  }

  test("pop on empty stack") {
    val stack = Stack[String]()
    assert(stack.pop.isEmpty)
  }

  test("stacks with different contents are not equal") {
    val a = Stack[String]().push("A").push("B")
    val b = Stack[String]().push("X").push("Y")
    assertNotEquals(a, b)
  }
