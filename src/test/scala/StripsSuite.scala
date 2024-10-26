import munit.FunSuite

class STRIPSTest extends FunSuite {

  test("getApplicableActions should return correct actions") {
    val state = States(Set("A", "B"))
    val action1 = Action("action1", States("A"), Set(_.add("C")))
    val action2 = Action("action2", States("C"), Set(_.add("D")))
    val action3 = Action("action3", States("B"), Set(_.add("E")))
    val actions = Set(action1, action2, action3)

    val applicableActions = getApplicableActions(state, actions)
    assertEquals(applicableActions, Set(action1, action3))
  }

  test("applyAction should correctly update state") {
    val initialState = States(Set("A", "B"))
    val action = Action("action", States("A"), Set(_.add("C"), _.remove("A")))
    val expectedState = States("B", "C")

    assertEquals(applyAction(initialState, action), expectedState)
  }

  test(
    "applyAction should correctly handle both positive and negative effects"
  ) {
    val initialState = States(Set("A", "B", "C"))
    val action =
      Action("action", States("A"), Set(_.add("D"), _.remove("B"), _.add("E")))
    val expectedState = States("A", "C", "D", "E")

    assertEquals(applyAction(initialState, action), expectedState)
  }

  test("stripsPlan should find a valid plan") {
    val moveAction =
      Action(
        "move",
        States("at_start"),
        Set(_.add("at_end"), _.remove("at_start"))
      )
    val problem = Problem(
      initialStates = States(Set("at_start")),
      goalStates = States(Set("at_end")),
      actions = Set(moveAction)
    )

    val plan: Set[(List[Action], States)] = stripsPlan(problem)
    val expected: Set[(List[Action], States)] =
      Set((List(moveAction), States(Set("at_end"))))

    assert(plan.nonEmpty)
    assertEquals(plan, expected)
  }

  test("stripsPlan should return None when no plan is possible") {
    val moveAction = Action("move", States("at_start"), Set(_.add("at_middle")))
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
      Set(_.add("at_end"), _.remove("at_start"))
    )

    val fireAction = Action(
      "fire weapon",
      States("has_weapon"),
      Set(_.add("fire_weapon"))
    )

    val eatAction = Action(
      "eat",
      States("hungry"),
      Set(_.remove("hungry"))
    )

    val problem = Problem(
      initialStates = States(Set("at_start", "hungry")),
      goalStates = States(Set("at_end")),
      actions = Set(moveAction, eatAction, fireAction)
    )

    val plans = stripsPlan(problem)

    val expectedActions = Set(
      List("eat", "move from start to end"),
      List("move from start to end", "eat")
    )

    val actual = plans.map(_._1.map(_.name))
    assertEquals(actual, expectedActions)

    assert(plans.forall { case (_, states) =>
      states == States("at_end")
    })
  }
}
