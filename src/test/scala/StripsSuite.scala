import munit.FunSuite

class STRIPSTest extends FunSuite {
  test("stripsPlan chooses a cheaper detour over an expensive direct goal") {
    val direct =
      Action("direct", _.has("start"), List(_ => States("goal")), cost = 5)
    val detour =
      Action("detour", _.has("start"), List(_ => States("middle")), cost = 1)
    val finish =
      Action("finish", _.has("middle"), List(_ => States("goal")), cost = 1)
    val problem = Problem(States("start"), States("goal"), _.has("goal"))
    val plan = stripsPlan(problem, Set(direct, detour, finish))
    assertEquals(plan, List(detour, finish))
  }

  test("stripsPlan compares total costs without Int overflow") {
    val direct =
      Action("direct", _.has("start"), List(_ => States("goal")), cost = 100)
    val detour =
      Action("detour", _.has("start"), List(_ => States("middle")), cost = 2)
    val finish = Action(
      "finish",
      _.has("middle"),
      List(_ => States("goal")),
      cost = Int.MaxValue
    )
    val problem = Problem(States("start"), States("goal"), _.has("goal"))
    assertEquals(stripsPlan(problem, Set(direct, detour, finish)), List(direct))
  }

  test("stripsPlan rejects negative action costs") {
    val action =
      Action("negative", _ => true, List(_ => States("goal")), cost = -1)
    val problem = Problem(States("start"), States("goal"), _.has("goal"))
    intercept[IllegalArgumentException](stripsPlan(problem, Set(action)))
  }

  test(
    "stripsPlan reports an exhausted search without claiming an iteration limit"
  ) {
    val output = new java.io.ByteArrayOutputStream
    val problem = Problem(States("start"), States("goal"), _.has("goal"))
    Console.withOut(output) {
      assertEquals(stripsPlan(problem, Set.empty), List.empty[Action])
    }
    assertEquals(
      output.toString.trim,
      "Warning: STRIPS planning exhausted the state space without finding a solution."
    )
  }

  test("stripsPlan reports the iteration limit when states remain unexplored") {
    val output = new java.io.ByteArrayOutputStream
    val problem = Problem(States("start"), States("goal"), _.has("goal"))
    Console.withOut(output) {
      assertEquals(
        stripsPlan(problem, Set.empty, maxIterations = 0),
        List.empty[Action]
      )
    }
    assertEquals(
      output.toString.trim,
      "Warning: STRIPS planning reached iteration limit of 0 without finding a solution."
    )
  }

  test("getApplicableActions should return correct actions") {
    val state = States(Set("A", "B"))
    val action1 = Action("action1", _.has("A"), List(_.add("C")))
    val action2 = Action("action2", _.has("C"), List(_.add("D")))
    val action3 = Action("action3", _.has("B"), List(_.add("E")))
    val actions = Set(action1, action2, action3)

    val applicableActions = getApplicableActions(state, actions).map(_.name)
    assertEquals(applicableActions, Set(action1.name, action3.name))
  }

  test("applyAction should correctly update state") {
    val initialState = States(Set("A", "B"))
    val action =
      Action("action", _ == States("A"), List(_.add("C"), _.remove("A")))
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
        List(_.add("D"), _.remove("B"), _.add("E"))
      )
    val expectedState = States("A", "C", "D", "E")

    assertEquals(applyAction(initialState, action), expectedState)
  }

  test("stripsPlan should find a valid plan") {
    val moveAction =
      Action(
        "move",
        _ == States("at_start"),
        List(_.add("at_end"), _.remove("at_start"))
      )
    val problem = Problem(
      initialStates = States(Set("at_start")),
      targetGoalPropositions = States(Set("at_end")),
      goalReached = (s: States) => s == States(Set("at_end"))
    )

    val plan = stripsPlan(problem, Set(moveAction))
    assertEquals(plan, List(moveAction))
  }

  test("stripsPlan should return None when no plan is possible") {
    val moveAction =
      Action("move", _.has("at_start"), List(_.add("at_middle")))
    val problem = Problem(
      initialStates = States(Set("at_start")),
      targetGoalPropositions = States(Set("at_end")),
      goalReached = (s: States) => s == States(Set("at_end"))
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
      List(_.filterNot(_.startsWith(locationPrefix)), _.add(atKitchen))
    )

    val doQuestAction = Action(
      "move to end",
      s => s.has(energyHigh) && s.doesNotHave(atEnd),
      List(_.filterNot(_.startsWith(locationPrefix)), _.add(atEnd))
    )

    val fireAction = Action(
      "fire weapon",
      _.has("has_weapon"),
      List(_.add("fire_weapon"))
    )

    val eatAction = Action(
      "eat",
      _.has(hungry, atKitchen),
      List(
        _.remove(hungry),
        _.filterNot(_.startsWith("energy_")),
        _.add(energyHigh)
      )
    )

    val actions =
      Set(doQuestAction, moveToKitchenAction, eatAction, fireAction)

    val problem = Problem(
      initialStates = States(Set(atStart, hungry)),
      targetGoalPropositions = States(Set(atEnd)),
      goalReached = (s: States) => s.has(atEnd)
    )

    val aStarPlan: List[Action] = stripsPlan(problem, actions)
    assertEquals(
      aStarPlan,
      List(moveToKitchenAction, eatAction, doQuestAction)
    )
  }

  test("stripsPlan should handle cycles in the state space") {
    val action1 = Action("toggle", _.has("A"), List(_.remove("A"), _.add("B")))
    val action2 =
      Action("toggle_back", _.has("B"), List(_.remove("B"), _.add("A")))
    val problem = Problem(
      initialStates = States("A"),
      targetGoalPropositions = States(Set("C")),
      goalReached = (s: States) => s.has("C")
    )
    val plan = stripsPlan(problem, Set(action1, action2))
    assert(plan.isEmpty)
  }

  test("stripsPlan should find optimal plan when multiple solutions exist") {
    val action1 = Action("direct", _.has("A"), List(_.add("C")))
    val action2 = Action("indirect1", _.has("A"), List(_.add("B")))
    val action3 = Action("indirect2", _.has("B"), List(_.add("C")))

    val problem = Problem(
      initialStates = States("A"),
      targetGoalPropositions = States(Set("C")),
      goalReached = (s: States) => s.has("C")
    )
    val plan = stripsPlan(problem, Set(action1, action2, action3))
    assertEquals(plan, List(action1)) // Should choose shortest path
  }

  test("stripsPlan should handle dependent actions in correct order") {
    val action1 = Action("first", _.has("A"), List(_.add("B")))
    val action2 = Action("second", _.has("B"), List(_.add("C")))
    val action3 = Action("third", _.has("C"), List(_.add("D")))

    val problem = Problem(
      initialStates = States("A"),
      targetGoalPropositions = States(Set("D")),
      goalReached = (s: States) => s.has("D")
    )
    val plan = stripsPlan(problem, Set(action1, action2, action3))
    assertEquals(plan, List(action1, action2, action3))
  }

  test("stripsPlan should handle multiple goal conditions") {
    val problem = Problem(
      initialStates = States("A"),
      targetGoalPropositions = States(Set("B", "C", "D")),
      goalReached = (states: States) => states.has("B", "C", "D")
    )
    val action =
      Action("multi", _.has("A"), List(_.add("B"), _.add("C"), _.add("D")))
    val plan = stripsPlan(problem, Set(action))
    assertEquals(plan, List(action))
  }

  test("stripsPlan should handle actions with no effects") {
    val action = Action("noop", _.has("A"), List())
    val problem = Problem(
      initialStates = States("A"),
      targetGoalPropositions = States(Set("B")),
      goalReached = (s: States) => s.has("B")
    )
    val plan = stripsPlan(problem, Set(action))
    assert(plan.isEmpty)
  }

  test("applyAction should preserve unaffected states") {
    val initialState = States("A", "B", "C")
    val action = Action("modify_one", _.has("A"), List(_.remove("A")))
    val expectedState = States("B", "C")
    assertEquals(applyAction(initialState, action), expectedState)
  }

  test("stripsPlan should handle resource consumption and production") {
    val problem = Problem(
      initialStates = States("has_money", "at_store"),
      targetGoalPropositions = States(Set("has_item")),
      goalReached = (s: States) => s.has("has_item")
    )
    val buyAction = Action(
      "buy",
      _.has("has_money", "at_store"),
      List(_.remove("has_money"), _.add("has_item"))
    )
    val plan = stripsPlan(problem, Set(buyAction))
    assertEquals(plan, List(buyAction))
  }

  test("stripsPlan should handle larger state spaces efficiently") {
    val actions = (1 to 100).map { i =>
      Action(s"action$i", _.has(s"state${i - 1}"), List(_.add(s"state$i")))
    }.toSet

    val problem = Problem(
      initialStates = States("state0"),
      targetGoalPropositions = States(Set("state100")),
      goalReached = (s: States) => s.has("state100")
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
      List(_.remove("at_home"), _.add("at_store")),
      cost = 2 // Walking takes more time/energy
    )

    val driveAction = Action(
      "drive_to_store",
      _.has("at_home", "has_car"),
      List(_.remove("at_home"), _.add("at_store")),
      cost = 1 // Driving is faster but requires a car
    )

    val problem = Problem(
      initialStates = States(Set("at_home", "has_car")),
      targetGoalPropositions = States(Set("at_store")),
      goalReached = (s: States) => s.has("at_store")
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
      Action(s"action$i", _.has(s"state${i - 1}"), List(_.add(s"state$i")))
    }.toSet

    // Add some misleading actions that create cycles but don't lead to goal
    val cycleActions = (1 to 10).map { i =>
      Action(
        s"cycle$i",
        _.has(s"state${i * 10}"),
        List(_.add(s"state${i * 10 - 5}"))
      )
    }.toSet

    val problem = Problem(
      initialStates = States("state0"),
      targetGoalPropositions = States(Set("state10000")),
      goalReached = (s: States) => s.has("state10000") // Unreachable goal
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
      List(_.add("C")),
      cost = 1
    )

    val expensiveRoute = List(
      Action("exp1", _.has("A"), List(_.add("B")), cost = 2),
      Action("exp2", _.has("B"), List(_.add("C")), cost = 2)
    )

    val problem = Problem(
      initialStates = States("A"),
      targetGoalPropositions = States(Set("C")),
      goalReached = (s: States) => s.has("C")
    )

    val plan = stripsPlan(problem, Set(cheapAction) ++ expensiveRoute)
    assertEquals(
      plan,
      List(cheapAction)
    ) // Should choose path with total cost 1 over path with total cost 4
  }

  test("getApplicableActions with empty action set should return empty set") {
    val state = States(Set("A"))
    val actions = Set.empty[Action]
    assertEquals(getApplicableActions(state, actions), Set.empty[Action])
  }

  test(
    "getApplicableActions with no applicable actions should return empty set"
  ) {
    val state = States(Set("A"))
    val action1 = Action("action1", _.has("B"), List(_.add("C")))
    val action2 = Action("action2", _.has("D"), List(_.add("E")))
    val actions = Set(action1, action2)
    assertEquals(getApplicableActions(state, actions), Set.empty[Action])
  }

  test(
    "getApplicableActions with all actions applicable should return all actions"
  ) {
    val state = States(Set("A", "B"))
    val action1 = Action("action1", _.has("A"), List(_.add("C")))
    val action2 = Action("action2", _.has("B"), List(_.add("D")))
    val actions = Set(action1, action2)
    assertEquals(getApplicableActions(state, actions), actions)
  }

  test("applyAction with no effects should not change the state") {
    val initialState = States("A", "B")
    val noopAction = Action("noop", _.has("A"), List.empty) // No effects
    val finalState = applyAction(initialState, noopAction)
    assertEquals(finalState, initialState)
  }

  test("applyAction with conflicting effects should apply them sequentially") {
    val initialState = States("A")
    // Action adds "B", then removes "B", then adds "C"
    val action = Action(
      "conflicting",
      _.has("A"),
      List(_.add("B"), _.remove("B"), _.add("C"))
    )
    val expectedState = States("A", "C") // "B" is added then removed
    assertEquals(applyAction(initialState, action), expectedState)
  }

  test("stripsPlan with no actions should return an empty plan") {
    val problem = Problem(
      initialStates = States("A"),
      targetGoalPropositions = States("B"),
      goalReached = _.has("B")
    )
    val plan = stripsPlan(problem, Set.empty[Action])
    assert(plan.isEmpty, "Plan should be empty when no actions are provided")
  }

  test(
    "stripsPlan when initial state is goal state should return an empty plan"
  ) {
    val problem = Problem(
      initialStates = States("A", "B"),
      targetGoalPropositions = States("B"),
      goalReached = _.has("B")
    )
    val action = Action("some_action", _.has("A"), List(_.add("C")))
    val plan = stripsPlan(problem, Set(action))
    assert(
      plan.isEmpty,
      "Plan should be empty if initial state is already the goal"
    )
  }

  test("stripsPlan should prefer zero-cost actions") {
    val actionFree =
      Action("free_action", _.has("A"), List(_.add("B")), cost = 0)
    val actionCostly =
      Action("costly_action", _.has("A"), List(_.add("B")), cost = 5)
    val problem = Problem(
      initialStates = States("A"),
      targetGoalPropositions = States("B"),
      goalReached = _.has("B")
    )
    val plan = stripsPlan(problem, Set(actionFree, actionCostly))
    assertEquals(plan, List(actionFree))
  }

  test(
    "stripsPlan should find optimal path even with potentially misleading heuristic target"
  ) {
    val actionToIntermediate = Action(
      "to_intermediate",
      _.has("start"),
      List((s: States) => s.remove("start").add("intermediate")),
      cost = 1
    )
    val actionFromIntermediateToGoal = Action(
      "intermediate_to_goal",
      _.has("intermediate"),
      List((s: States) => s.remove("intermediate").add("goal")),
      cost = 5
    ) // Total cost 6 via intermediate
    val actionDirectToGoal = Action(
      "direct_to_goal",
      _.has("start"),
      List((s: States) => s.remove("start").add("goal")),
      cost = 3
    ) // Optimal

    val problem = Problem(
      initialStates = States("start"),
      // Heuristic targets "intermediate" strongly, but "goal" is the true objective
      targetGoalPropositions = States("intermediate", "goal"),
      goalReached = _.has("goal")
    )

    val plan = stripsPlan(
      problem,
      Set(
        actionToIntermediate,
        actionFromIntermediateToGoal,
        actionDirectToGoal
      )
    )
    assertEquals(
      plan,
      List(actionDirectToGoal),
      "Should choose the direct, cheaper path to the actual goal"
    )
  }
}
