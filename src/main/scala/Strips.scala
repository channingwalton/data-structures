import scala.collection.mutable.PriorityQueue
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
    if problem.goalReached(currentStates) then Set((plan, currentStates))
    else if depth >= maxDepth then Set.empty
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

// https://www.redblobgames.com/pathfinding/a-star/introduction.html
def stripsPlanAStar(
    problem: Problem,
    actions: Set[Action]
): List[Action] =
  import scala.collection.mutable
  import scala.util.control.Breaks.*

  def heauristic(goal: States, next: States): Int =
    goal.diff(next).size

  case class QEntry(priority: Int, states: States)
  object QEntry:
    given Ordering[QEntry] = Ordering.by(_.priority)
  case class Step(
      states: States,
      action: Option[Action]
  ) // action that led to the state

  val frontier = PriorityQueue[QEntry](QEntry(0, problem.initialStates))
  val came_from = mutable.Map[States, Option[Step]]()
  val cost_so_far = mutable.Map[States, Int]()

  came_from.update(problem.initialStates, None)
  cost_so_far.update(problem.initialStates, 0)

  breakable {
    while (frontier.nonEmpty) {
      val current = frontier.head
      if problem.goalReached(current.states) then break()
      getApplicableActions(current.states, actions).foreach { action =>
        val next = applyAction(current.states, action)
        val new_cost = cost_so_far(current.states) + 1 // calc cost?
        if !cost_so_far.contains(next) || new_cost < cost_so_far(next) then
          cost_so_far.update(next, new_cost)
          val priority = new_cost + heauristic(problem.initialStates, next)
          frontier.enqueue(QEntry(priority, next))
          came_from.update(next, Some(Step(current.states, Some(action))))
      }
    }
  }

  val flip = came_from
    .collect { case (k, Some(v)) =>
      (v.states, Step(k, v.action))
    }

  def createPath(
      from: States,
      acc: List[Action],
      steps: Map[States, Step]
  ): List[Action] =
    steps.get(from) match {
      case Some(Step(states, Some(action))) =>
        createPath(states, action :: acc, steps)
      case _ => acc
    }

  createPath(
    problem.initialStates,
    Nil,
    flip.toMap
  ).reverse

def getApplicableActions(states: States, actions: Set[Action]): Set[Action] =
  actions.filter(action => action.preconditions(states))

def applyAction(states: States, action: Action): States =
  action.effects.foldLeft(states)((acc, e) => e(acc))
