opaque type States = Set[String]
object States:
  def apply(states: Set[String]): States = states
  def apply(state: String*): States = States(state.toSet)

  extension (states: States)
    def add(state: String): States = States(states + state)
    def remove(state: String): States = States(states - state)

case class Action(
    name: String,
    preconditions: States,
    effects: Set[States => States]
)

case class Problem(
    initialStates: States,
    goalStates: States,
    actions: Set[Action]
)

def stripsPlan(
    problem: Problem,
    maxDepth: Int = 1000
): Set[(List[Action], States)] =
  def loop(
      currentStates: States,
      plan: List[Action],
      depth: Int
  ): Set[(List[Action], States)] =
    if depth >= maxDepth then Set.empty
    else if isGoalReached(currentStates, problem.goalStates) then
      Set((plan, currentStates))
    else
      val applicableActions: Set[Action] =
        getApplicableActions(currentStates, problem.actions)
      if applicableActions.isEmpty then Set.empty
      else
        applicableActions
          .flatMap { action =>
            val newStates = applyAction(currentStates, action)
            loop(newStates, plan :+ action, depth + 1)
          }

  loop(problem.initialStates, List.empty, 0)

def isGoalReached(currentState: States, goalState: States): Boolean =
  goalState == currentState

def getApplicableActions(states: States, actions: Set[Action]): Set[Action] =
  actions.filter(action => action.preconditions.subsetOf(states))

def applyAction(states: States, action: Action): States =
  action.effects.foldLeft(states)((acc, e) => e(acc))
