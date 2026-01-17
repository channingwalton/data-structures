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
    targetGoalPropositions: States, // Added: The set of facts for the heuristic to target
    goalReached: States => Boolean // Remains: The definitive function to check if goal is met
)

// https://www.redblobgames.com/pathfinding/a-star/introduction.html
def stripsPlan(
    problem: Problem,
    actions: Set[Action],
    maxIterations: Int = 100000
): List[Action] = {
  // Precompute action effects for faster lookup
  val actionsByPrecondition: Map[States => Boolean, Set[Action]] =
    actions.groupBy(_.applicable)
  // Removed: val goalFacts = problem.initialStates (this was the problematic line)

  case class Node(state: States, plan: List[Action], cost: Int)

  def heuristic(state: States): Int = {
    // Calculate missing goals based on the new targetGoalPropositions from the Problem.
    // This now correctly represents facts in the target goal set that are NOT in the current state.
    val missingGoals = problem.targetGoalPropositions.difference(state).size

    // This part counts how many groups of actions (grouped by their precondition function)
    // are applicable in the current state.
    // Subtracting it makes states with fewer applicable action groups (potentially more constrained)
    // appear worse if missingGoals is high, or better if missingGoals is low.
    val applicableActionGroups = actionsByPrecondition.count {
      case (preconditionFunction, _) =>
        preconditionFunction(state)
    }
    // A common heuristic pattern: (cost to achieve missing goals) - (measure of state "flexibility" or "progress")
    // The weighting (e.g., * 10) can be tuned.
    missingGoals * 10 - applicableActionGroups
  }

  // Use mutable priority queue for efficient frontier management
  val frontier = mutable.PriorityQueue.empty[Node](using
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

    // The problem.goalReached function is still the ultimate decider for a solution
    if (problem.goalReached(node.state)) return node.plan

    if (!visited.contains(node.state)) {
      val _ = visited.add(node.state)

      // Get applicable actions efficiently using precomputed map
      val applicableActions = actionsByPrecondition
        .filter(_._1(node.state)) // _._1 is the precondition function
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
