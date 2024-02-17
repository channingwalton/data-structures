class StackSuite extends munit.FunSuite:
  test("push and pop") {
    val stack = Stack().push("A").push("B").push("C")
    assert(stack.peek == Some("C"))
    assert(stack.pop == Some("C"))
    assert(stack == Stack().push("A").push("B"))
  }
