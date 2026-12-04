// -*- mode: Bluespec; -*-
/// Scenario tests for Stack.qnt. They follow src/test/scala/StackSuite.scala.
module Stack_test {
  import Stack(VALUES = Set(1, 2, 3)).* from "./Stack"
  import LinkedListOps.* from "./LinkedList"

  run pushAndPopTest =
    init
      .then(push(1))
      .then(push(2))
      .then(pop)
      .expect(lastPop == Popped({ impl: Some(2), spec: Some(2) }))
      .then(pop)
      .expect(lastPop == Popped({ impl: Some(1), spec: Some(1) }) and stack == List())

  run isEmptyTest =
    init
      .expect(stack == List())
      .then(push(1))
      .expect(stack != List())

  run sizeTest =
    init
      .then(push(1))
      .then(push(2))
      .then(push(3))
      .expect(llSize(stack) == 3)

  run popOnEmptyStackTest =
    init
      .then(pop)
      .expect(lastPop == Popped({ impl: None, spec: None }) and stack == List())
}
