import munit.FunSuite

class STRIPSTest extends FunSuite {

  test("getApplicableActions should return correct actions") {
    val state = States(Set("A", "B"))
    val action1 = Action("action1", _.has("A"), Set(_.add("C")))
    val action2 = Action("action2", _.has("C"), Set(_.add("D")))
    val action3 = Action("action3", _.has("B"), Set(_.add("E")))
    val actions = Set(action1, action2, action3)

    val applicableActions = getApplicableActions(state, actions).map(_.name)
    assertEquals(applicableActions, Set(action1.name, action3.name))
  }

  test("applyAction should correctly update state") {
    val initialState = States(Set("A", "B"))
    val action =
      Action("action", _ == States("A"), Set(_.add("C"), _.remove("A")))
    val expectedState = States("B", "C")

    assertEquals(applyAction(initialState, action), expectedState)
  }

  test(
    "applyAction should correctly handle both positive and negative effects"
  ) {
    val initialState = States(Set("A", "B", "C"))
    val action =
      Action(
        "action",
        _ == States("A"),
        Set(_.add("D"), _.remove("B"), _.add("E"))
      )
    val expectedState = States("A", "C", "D", "E")

    assertEquals(applyAction(initialState, action), expectedState)
  }

  test("stripsPlan should find a valid plan") {
    val moveAction =
      Action(
        "move",
        _ == States("at_start"),
        Set(_.add("at_end"), _.remove("at_start"))
      )
    val problem = Problem(
      initialStates = States(Set("at_start")),
      _ == States(Set("at_end"))
    )

    val plan: Set[(List[Action], States)] = stripsPlan(problem, Set(moveAction))
    val expected: Set[(List[Action], States)] =
      Set((List(moveAction), States(Set("at_end"))))

    assert(plan.nonEmpty)
    assertEquals(plan, expected)
  }

  test("stripsPlan should return None when no plan is possible") {
    val moveAction =
      Action("move", _.has("at_start"), Set(_.add("at_middle")))
    val problem = Problem(
      initialStates = States(Set("at_start")),
      _ == States(Set("at_end"))
    )

    val plan = stripsPlan(problem, Set(moveAction))
    assert(plan.isEmpty)
  }

  test("solve two problems") {
    val locationPrefix = "at_"
    val atStart = s"${locationPrefix}start"
    val atKitchen = s"${locationPrefix}kitchen"
    val energyHigh = "energy_high"
    val atEnd = s"${locationPrefix}end"
    val hungry = "hungry"

    val moveToKitchenAction = Action(
      "move to kitchen",
      _.doesNotHave(atKitchen),
      Set(_.filterNot(_.startsWith(locationPrefix)), _.add(atKitchen))
    )

    val doQuestAction = Action(
      "move to end",
      s => s.has(energyHigh) && s.doesNotHave(atEnd),
      Set(_.filterNot(_.startsWith(locationPrefix)), _.add(atEnd))
    )

    val fireAction = Action(
      "fire weapon",
      _.has("has_weapon"),
      Set(_.add("fire_weapon"))
    )

    val eatAction = Action(
      "eat",
      _.has(hungry, atKitchen),
      Set(
        _.remove(hungry),
        _.filterNot(_.startsWith("energy_")),
        _.add(energyHigh)
      )
    )

    val actions =
      Set(doQuestAction, moveToKitchenAction, eatAction, fireAction)

    val problem = Problem(
      initialStates = States(Set(atStart, hungry)),
      _.has(atEnd)
    )

    val plans = stripsPlan(problem, actions)

    val expectedActions = Set(
      List(
        "move to kitchen",
        "eat",
        "move to end"
      )
    )

    val actual = plans.map(_._1.map(_.name))
    assertEquals(actual, expectedActions)

    assert(plans.forall { case (_, states) =>
      states == States(atEnd, energyHigh)
    })

    val aStarPlan: List[Action] = stripsPlanAStar(problem, actions)
    assertEquals(
      aStarPlan,
      List(moveToKitchenAction, eatAction, doQuestAction)
    )
  }
}
