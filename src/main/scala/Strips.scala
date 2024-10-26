opaque type States = Set[String]
object States:
  def apply(states: Set[String]): States = states
  def apply(state: String*): States = States(state.toSet)

  extension (states: States)
    def add(state: String): States = States(states + state)
    def remove(state: String): States = States(states - state)
    def filterNot(pred: String => Boolean): States = States(
      states.filterNot(pred)
    )
    def doesNotHave(state: String): Boolean = !has(state)
    def has(entries: String*): Boolean = entries.toSet.subsetOf(states)

case class Action(
    name: String,
    preconditions: States => Boolean,
    effects: Set[States => States]
)

case class Problem(
    initialStates: States,
    goalStates: States
)

def stripsPlan(
    problem: Problem,
    actions: Set[Action],
    maxDepth: Int = 10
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
      getApplicableActions(currentStates, actions)
        .flatMap { action =>
          loop(
            currentStates = applyAction(currentStates, action),
            plan = plan :+ action,
            depth = depth + 1
          )
        }

  loop(problem.initialStates, List.empty, 0)

def isGoalReached(currentState: States, goalState: States): Boolean =
  goalState == currentState

def getApplicableActions(states: States, actions: Set[Action]): Set[Action] =
  actions.filter(action => action.preconditions(states))

def applyAction(states: States, action: Action): States =
  action.effects.foldLeft(states)((acc, e) => e(acc))
