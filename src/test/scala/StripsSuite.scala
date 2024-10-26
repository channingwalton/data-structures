import munit.FunSuite

class STRIPSTest extends FunSuite {

  test("isGoalReached should return true when goal is reached") {
    val currentState = States("A", "B", "C")
    val goalState = States("A", "B")
    assert(isGoalReached(currentState, goalState))
  }

  test("isGoalReached should return false when goal is not reached") {
    val currentState = States(Set("A", "B"))
    val goalState = States(Set("A", "B", "C"))
    assert(!isGoalReached(currentState, goalState))
  }

  test("getApplicableActions should return correct actions") {
    val state = States(Set("A", "B"))
    val action1 = Action("action1", States("A"), Set("C"))
    val action2 = Action("action2", States("C"), Set("D"))
    val action3 = Action("action3", States("B"), Set("E"))
    val actions = Set(action1, action2, action3)

    val applicableActions = getApplicableActions(state, actions)
    assertEquals(applicableActions, Set(action1, action3))
  }

  test("applyAction should correctly update state") {
    val initialState = States(Set("A", "B"))
    val action = Action("action", States("A"), Set("C", "not_A"))
    val expectedState = States(Set("B", "C", "not_A"))

    assertEquals(applyAction(initialState, action), expectedState)
  }

  test(
    "applyAction should correctly handle both positive and negative effects"
  ) {
    val initialState = States(Set("A", "B", "C"))
    val action = Action("action", States("A"), Set("D", "not_B", "E"))
    val expectedState = States(Set("A", "C", "not_B", "D", "E"))

    assertEquals(applyAction(initialState, action), expectedState)
  }

  test("stripsPlan should find a valid plan") {
    val moveAction =
      Action("move", States("at_start"), Set("at_end", "not_at_start"))
    val problem = Problem(
      initialStates = States(Set("at_start")),
      goalStates = States(Set("at_end")),
      actions = Set(moveAction)
    )

    val plan = stripsPlan(problem)
    assert(plan.isDefined)
    assertEquals(
      plan.get,
      (List(moveAction), States(Set("at_end")))
    )
  }

  test("stripsPlan should return None when no plan is possible") {
    val moveAction = Action("move", States("at_start"), Set("at_middle"))
    val problem = Problem(
      initialStates = States(Set("at_start")),
      goalStates = States(Set("at_end")),
      actions = Set(moveAction)
    )

    val plan = stripsPlan(problem)
    assert(plan.isEmpty)
  }

  test("solve two problems") {
    val moveAction = Action(
      "move from start to end",
      States("at_start"),
      Set("at_end", "not_at_start")
    )

    val fireAction = Action(
      "fire weapon",
      States("has_weapon"),
      Set("fire_weapion")
    )

    val eatAction = Action(
      "eat",
      States("hungry"),
      Set("not_hungry")
    )

    val problem = Problem(
      initialStates = States(Set("at_start", "hungry")),
      goalStates = States(Set("at_end", "not_hungry")),
      actions = Set(moveAction, eatAction, fireAction)
    )

    val (plan, state) = stripsPlan(problem).get
    assertEquals(plan, List(moveAction, eatAction))
    assertEquals(state, States(Set("at_end")))
  }
}
