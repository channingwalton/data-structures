case class Action(
    name: String,
    preconditions: Set[String],
    effects: Set[String]
)

case class States(states: Set[String])

case class Problem(
    initialStates: States,
    goalStates: States,
    actions: Set[Action]
)

def stripsPlan(
    problem: Problem,
    maxDepth: Int = 1000
): Option[(List[Action], States)] =
  def loop(
      currentStates: States,
      plan: List[Action],
      depth: Int
  ): Option[(List[Action], States)] =
    if depth >= maxDepth then None // Prevent infinite loops
    else if isGoalReached(currentStates, problem.goalStates) then
      Some((plan, currentStates))
    else
      val applicableActions =
        getApplicableActions(currentStates, problem.actions)
      if applicableActions.isEmpty then None // No solution found
      else
        applicableActions.iterator
          .flatMap { action =>
            val newStates = applyAction(currentStates, action)
            loop(newStates, plan :+ action, depth + 1)
          }
          .nextOption()

  val res = loop(problem.initialStates, List.empty, 0)
  res.map { case (plan, finalStates) =>
    (plan, States(finalStates.states.filterNot(_.startsWith("not_"))))
  }

def isGoalReached(currentState: States, goalState: States): Boolean =
  goalState.states.subsetOf(currentState.states)

def getApplicableActions(states: States, actions: Set[Action]): Set[Action] =
  actions.filter(action => action.preconditions.subsetOf(states.states))

def applyAction(states: States, action: Action): States =
  val (posEffects, negEffects) = action.effects.partition(!_.startsWith("not_"))
  val removedstates = negEffects.map(_.substring(4)) ++ posEffects
  States((states.states -- removedstates) ++ action.effects)

// Example usage
@main def runStrips(): Unit =
  val moveAction = Action(
    "move from start to end",
    Set("at_start"),
    Set("at_end", "not_at_start")
  )

  val fireAction = Action(
    "fire weapon",
    Set("has_weapon"),
    Set("fire_weapion")
  )

  val eatAction = Action(
    "eat",
    Set("hungry"),
    Set("not_hungry")
  )

  val problem = Problem(
    initialStates = States(Set("at_start", "hungry")),
    goalStates = States(Set("at_end", "not_hungry")),
    actions = Set(moveAction, eatAction, fireAction)
  )

  stripsPlan(problem) match
    case Some(plan, finalStates) =>
      println(s"Plan found: ${plan.map(_.name).mkString(", ")}")
      println(s"Final state: ${finalStates.states.mkString(", ")}")
    case None => println("No plan found")
