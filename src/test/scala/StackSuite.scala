class StackSuite extends munit.FunSuite:
  test("push and pop") {
    val stack = Stack().push("A").push("B").push("C")
    assert(stack.peek.contains("C"))
    assert(stack.pop.contains("C"))
    assert(stack == Stack().push("A").push("B"))
  }

  test("isEmpty") {
    val stack = Stack().push("A")
    assert(!stack.isEmpty)
    assert(stack.pop.nonEmpty)
    assert(stack.isEmpty)
  }

  test("size") {
    val stack = Stack().push("A").push("B").push("C")
    assert(stack.size == 3)
    assert(stack.pop.nonEmpty)
    assert(stack.size == 2)
  }

  test("pop on empty stack") {
    val stack = Stack()
    assert(stack.pop.isEmpty)
  }
