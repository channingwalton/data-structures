import scala.collection.mutable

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
    def difference(other: States): States = States(states -- other)
    def size: Int = states.size

case class Action(
    name: String,
    applicable: States => Boolean,
    effects: List[States => States],
    cost: Int = 1
)

case class Problem(
    initialStates: States,
    targetGoalPropositions: States,
    goalReached: States => Boolean
)

// https://www.redblobgames.com/pathfinding/a-star/introduction.html
def stripsPlan(
    problem: Problem,
    actions: Set[Action],
    maxIterations: Int = 100000
): List[Action] = {
  require(actions.forall(_.cost >= 0), "action costs must be non-negative")

  val actionsByPrecondition: Map[States => Boolean, Set[Action]] =
    actions.groupBy(_.applicable)

  case class Node(state: States, plan: List[Action], cost: Long)

  def heuristic(state: States): Int = {
    val missingGoals = problem.targetGoalPropositions.difference(state).size
    val applicableActionGroups = actionsByPrecondition.count {
      case (precondition, _) => precondition(state)
    }
    missingGoals * 10 - applicableActionGroups
  }

  // The heuristic can overestimate cost, so use it only to break cost ties.
  val frontier = mutable.PriorityQueue.empty[Node](using
    Ordering.by[Node, (Long, Int)](n => (n.cost, heuristic(n.state))).reverse
  )
  val visited = mutable.HashSet[States]()
  val costSoFar = mutable.HashMap[States, Long]()

  frontier.enqueue(Node(problem.initialStates, Nil, 0))
  costSoFar(problem.initialStates) = 0

  var iterations = 0

  while (frontier.nonEmpty && iterations < maxIterations) {
    iterations += 1
    val node = frontier.dequeue()

    if (problem.goalReached(node.state)) return node.plan

    if (!visited.contains(node.state)) {
      val _ = visited.add(node.state)

      val applicableActions = actionsByPrecondition
        .filter(_._1(node.state))
        .values
        .flatten

      for {
        action <- applicableActions
        newState = applyAction(node.state, action)
        newCost = node.cost + action.cost
        if !visited.contains(newState) &&
          (!costSoFar.contains(newState) || newCost < costSoFar(newState))
      } {
        costSoFar(newState) = newCost
        frontier.enqueue(Node(newState, node.plan :+ action, newCost))
      }
    }
  }

  if frontier.nonEmpty then
    println(
      s"Warning: STRIPS planning reached iteration limit of $maxIterations without finding a solution."
    )
  else
    println(
      "Warning: STRIPS planning exhausted the state space without finding a solution."
    )
  List.empty
}

def getApplicableActions(states: States, actions: Set[Action]): Set[Action] =
  actions.filter(action => action.applicable(states))

def applyAction(states: States, action: Action): States =
  action.effects.foldLeft(states)((acc, e) => e(acc))
