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

    val plan = stripsPlan(problem, Set(moveAction))
    assertEquals(plan, List(moveAction))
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

    val aStarPlan: List[Action] = stripsPlan(problem, actions)
    assertEquals(
      aStarPlan,
      List(moveToKitchenAction, eatAction, doQuestAction)
    )
  }

  test("stripsPlan should handle cycles in the state space") {
    val action1 = Action("toggle", _.has("A"), Set(_.remove("A"), _.add("B")))
    val action2 =
      Action("toggle_back", _.has("B"), Set(_.remove("B"), _.add("A")))
    val problem = Problem(
      initialStates = States("A"),
      _.has("C")
    )
    val plan = stripsPlan(problem, Set(action1, action2))
    assert(plan.isEmpty)
  }

  test("stripsPlan should find optimal plan when multiple solutions exist") {
    val action1 = Action("direct", _.has("A"), Set(_.add("C")))
    val action2 = Action("indirect1", _.has("A"), Set(_.add("B")))
    val action3 = Action("indirect2", _.has("B"), Set(_.add("C")))

    val problem = Problem(
      initialStates = States("A"),
      _.has("C")
    )
    val plan = stripsPlan(problem, Set(action1, action2, action3))
    assertEquals(plan, List(action1)) // Should choose shortest path
  }

  test("stripsPlan should handle dependent actions in correct order") {
    val action1 = Action("first", _.has("A"), Set(_.add("B")))
    val action2 = Action("second", _.has("B"), Set(_.add("C")))
    val action3 = Action("third", _.has("C"), Set(_.add("D")))

    val problem = Problem(
      initialStates = States("A"),
      _.has("D")
    )
    val plan = stripsPlan(problem, Set(action1, action2, action3))
    assertEquals(plan, List(action1, action2, action3))
  }

  test("stripsPlan should handle multiple goal conditions") {
    val problem = Problem(
      initialStates = States("A"),
      states => states.has("B", "C", "D")
    )
    val action =
      Action("multi", _.has("A"), Set(_.add("B"), _.add("C"), _.add("D")))
    val plan = stripsPlan(problem, Set(action))
    assertEquals(plan, List(action))
  }

  test("stripsPlan should handle actions with no effects") {
    val action = Action("noop", _.has("A"), Set())
    val problem = Problem(
      initialStates = States("A"),
      _.has("B")
    )
    val plan = stripsPlan(problem, Set(action))
    assert(plan.isEmpty)
  }

  test("applyAction should preserve unaffected states") {
    val initialState = States("A", "B", "C")
    val action = Action("modify_one", _.has("A"), Set(_.remove("A")))
    val expectedState = States("B", "C")
    assertEquals(applyAction(initialState, action), expectedState)
  }

  test("stripsPlan should handle resource consumption and production") {
    val problem = Problem(
      initialStates = States("has_money", "at_store"),
      _.has("has_item")
    )
    val buyAction = Action(
      "buy",
      _.has("has_money", "at_store"),
      Set(_.remove("has_money"), _.add("has_item"))
    )
    val plan = stripsPlan(problem, Set(buyAction))
    assertEquals(plan, List(buyAction))
  }

  test("stripsPlan should handle larger state spaces efficiently") {
    val actions = (1 to 100).map { i =>
      Action(s"action$i", _.has(s"state${i - 1}"), Set(_.add(s"state$i")))
    }.toSet

    val problem = Problem(
      initialStates = States("state0"),
      _.has("state100")
    )

    val plan = stripsPlan(problem, actions)
    assert(plan.nonEmpty)
    assert(plan.length == 100)
  }

  test("stripsPlan should respect action-specific costs") {
    // Define actions with different costs
    val walkAction = Action(
      "walk_to_store",
      _.has("at_home"),
      Set(_.remove("at_home"), _.add("at_store")),
      cost = 2 // Walking takes more time/energy
    )

    val driveAction = Action(
      "drive_to_store",
      _.has("at_home", "has_car"),
      Set(_.remove("at_home"), _.add("at_store")),
      cost = 1 // Driving is faster but requires a car
    )

    val problem = Problem(
      initialStates = States(Set("at_home", "has_car")),
      _.has("at_store")
    )

    val plan = stripsPlan(problem, Set(walkAction, driveAction))
    assertEquals(
      plan,
      List(driveAction)
    ) // Should choose driving as it's cheaper
  }

  test("stripsPlan should respect iteration limit") {
    // Create a problem with a very large search space
    val actions = (1 to 1000).map { i =>
      // Each action depends on previous state and creates new state
      Action(s"action$i", _.has(s"state${i - 1}"), Set(_.add(s"state$i")))
    }.toSet

    // Add some misleading actions that create cycles but don't lead to goal
    val cycleActions = (1 to 10).map { i =>
      Action(
        s"cycle$i",
        _.has(s"state${i * 10}"),
        Set(_.add(s"state${i * 10 - 5}"))
      )
    }.toSet

    val problem = Problem(
      initialStates = States("state0"),
      _.has("state10000") // Unreachable goal
    )

    // Set a small iteration limit to ensure it terminates quickly
    val plan = stripsPlan(problem, actions ++ cycleActions, maxIterations = 50)

    // Should terminate due to iteration limit without finding a solution
    assert(plan.isEmpty)
  }

  test("stripsPlan should find optimal plan considering action costs") {
    val cheapAction = Action(
      "cheap",
      _.has("A"),
      Set(_.add("C")),
      cost = 1
    )

    val expensiveRoute = List(
      Action("exp1", _.has("A"), Set(_.add("B")), cost = 2),
      Action("exp2", _.has("B"), Set(_.add("C")), cost = 2)
    )

    val problem = Problem(
      initialStates = States("A"),
      _.has("C")
    )

    val plan = stripsPlan(problem, Set(cheapAction) ++ expensiveRoute)
    assertEquals(
      plan,
      List(cheapAction)
    ) // Should choose path with total cost 1 over path with total cost 4
  }
}
