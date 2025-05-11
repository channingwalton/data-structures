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

/** Represents an action that can be taken in the planning system
  * @param name
  *   The name of the action for identification
  * @param applicable
  *   A function that checks if the action can be performed in the given state
  * @param effects
  *   A set of functions that modify the state when the action is performed
  * @param cost
  *   The cost of performing this action (defaults to 1)
  */
case class Action(
    name: String,
    applicable: States => Boolean,
    effects: Set[States => States],
    cost: Int = 1
)

case class Problem(
    initialStates: States,
    goalReached: States => Boolean
)

// https://www.redblobgames.com/pathfinding/a-star/introduction.html
def stripsPlan(
    problem: Problem,
    actions: Set[Action],
    maxIterations: Int = 100000
): List[Action] = {
  // Precompute action effects and goal facts for faster lookup
  val actionsByPrecondition: Map[States => Boolean, Set[Action]] =
    actions.groupBy(_.applicable)
  val goalFacts = problem.initialStates

  case class Node(state: States, plan: List[Action], cost: Int)

  def heuristic(state: States): Int = {
    val missingGoals = goalFacts.difference(state).size
    val availableActions = actionsByPrecondition.count { case (pre, _) =>
      pre(state)
    }
    missingGoals * 10 - availableActions
  }

  // Use mutable priority queue for efficient frontier management
  val frontier = mutable.PriorityQueue.empty[Node](
    Ordering.by[Node, Int](n => -(n.cost + heuristic(n.state)))
  )

  // Use mutable HashSet for O(1) visited state lookups
  val visited = mutable.HashSet[States]()

  // Use mutable HashMap for efficient cost tracking
  val costSoFar = mutable.HashMap[States, Int]()

  frontier.enqueue(Node(problem.initialStates, Nil, 0))
  costSoFar(problem.initialStates) = 0

  // Add iteration counter to prevent potential infinite loops
  var iterations = 0

  while (frontier.nonEmpty && iterations < maxIterations) {
    iterations += 1
    val node = frontier.dequeue()

    if (problem.goalReached(node.state)) return node.plan

    if (!visited.contains(node.state)) {
      val _ = visited.add(node.state)

      // Get applicable actions efficiently using precomputed map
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

  // If we've reached the maximum number of iterations without finding a solution,
  // we either have an extremely complex problem or there might be a potential loop
  println(
    s"Warning: STRIPS planning reached iteration limit of $maxIterations without finding a solution."
  )
  List.empty
}

def getApplicableActions(states: States, actions: Set[Action]): Set[Action] =
  actions.filter(action => action.applicable(states))

def applyAction(states: States, action: Action): States =
  action.effects.foldLeft(states)((acc, e) => e(acc))
