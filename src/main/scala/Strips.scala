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

case class Action(
    name: String,
    preconditions: States => Boolean,
    effects: Set[States => States]
)

case class Problem(
    initialStates: States,
    goalReached: States => Boolean
)

// https://www.redblobgames.com/pathfinding/a-star/introduction.html
def stripsPlanAStar(problem: Problem, actions: Set[Action]): List[Action] = {

  def reconstructPath(
      start: States,
      goal: States,
      cameFrom: mutable.Map[States, Step]
  ): List[Action] = {
    var current = goal
    val path = mutable.ListBuffer[Action]()

    while current != start do
      cameFrom.get(current) match
        case Some(Step(prev, Some(action))) =>
          path.prepend(action)
          current = prev
        case _ => return List.empty // Invalid path

    path.toList
  }

  case class QEntry(priority: Int, states: States, cost: Int)
  object QEntry:
    given Ordering[QEntry] =
      Ordering.by(-_.priority) // Negative for min-heap behavior

  case class Step(states: States, action: Option[Action])

  def heuristic(states: States): Int = {
    // Count how many goal conditions are not yet satisfied
    val goalFacts = states.toSet
    val currentFacts = states.toSet
    (goalFacts -- currentFacts).size
  }

  def calculatePriority(cost: Int, states: States): Int = {
    // f(n) = g(n) + h(n) where:
    // g(n) is the cost so far (cost)
    // h(n) is the estimated cost to goal (heuristic)
    cost + heuristic(states)
  }

  val frontier = mutable.PriorityQueue[QEntry]()
  val cameFrom = mutable.Map[States, Step]()
  val costSoFar = mutable.Map[States, Int]()

  // Initialize with start state
  frontier.enqueue(QEntry(0, problem.initialStates, 0))
  costSoFar(problem.initialStates) = 0

  // Main A* loop
  while (frontier.nonEmpty) {
    val current = frontier.dequeue()

    // Found goal
    if problem.goalReached(current.states) then
      return reconstructPath(problem.initialStates, current.states, cameFrom)

    // Explore neighbors
    for
      action <- getApplicableActions(current.states, actions)
      next = applyAction(current.states, action)
      newCost = current.cost + 1 // Could be more sophisticated
    do
      if !costSoFar.contains(next) || newCost < costSoFar(next) then
        costSoFar(next) = newCost
        val priority = calculatePriority(newCost, next)
        frontier.enqueue(QEntry(priority, next, newCost))
        cameFrom(next) = Step(current.states, Some(action))
  }

  // No path found
  List.empty
}

def getApplicableActions(states: States, actions: Set[Action]): Set[Action] =
  actions.filter(action => action.preconditions(states))

def applyAction(states: States, action: Action): States =
  action.effects.foldLeft(states)((acc, e) => e(acc))
