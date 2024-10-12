// Define core components
case class Action(
    name: String,
    preconditions: Set[String],
    effects: Set[String]
)

case class State(facts: Set[String])

case class Problem(initialState: State, goalState: State, actions: Set[Action])

// STRIPS planner
def stripsPlan(problem: Problem, maxDepth: Int = 1000): Option[List[Action]] =
  def loop(
      currentState: State,
      plan: List[Action],
      depth: Int
  ): Option[List[Action]] =
    if depth >= maxDepth then None // Prevent infinite loops
    else if isGoalReached(currentState, problem.goalState) then Some(plan)
    else
      val applicableActions =
        getApplicableActions(currentState, problem.actions)
      if applicableActions.isEmpty then None // No solution found
      else
        applicableActions.iterator
          .flatMap { action =>
            val newState = applyAction(currentState, action)
            loop(newState, plan :+ action, depth + 1)
          }
          .nextOption()

  loop(problem.initialState, List.empty, 0)

// Helper functions
def isGoalReached(currentState: State, goalState: State): Boolean =
  goalState.facts.subsetOf(currentState.facts)

def getApplicableActions(state: State, actions: Set[Action]): Set[Action] =
  actions.filter(action => action.preconditions.subsetOf(state.facts))

def chooseAction(actions: Set[Action]): Action =
  actions.head // Simple implementation; can be improved with heuristics

def applyAction(state: State, action: Action): State =
  val (posEffects, negEffects) = action.effects.partition(!_.startsWith("not_"))
  val removedFacts = negEffects.map(_.substring(4)) ++ posEffects
  State((state.facts -- removedFacts) ++ action.effects)

// Example usage
@main def runStrips(): Unit =
  val moveAction = Action(
    "move",
    Set("at_start"),
    Set("at_end", "not_at_start")
  )

  val problem = Problem(
    initialState = State(Set("at_start")),
    goalState = State(Set("at_end")),
    actions = Set(moveAction)
  )

  stripsPlan(problem) match
    case Some(plan) =>
      println(s"Plan found: ${plan.map(_.name).mkString(", ")}")
    case None => println("No plan found")
