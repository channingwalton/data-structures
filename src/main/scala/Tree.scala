sealed trait Tree[+A]:
  def value: A

  def depth: Int = this match
    case Leaf(_)                => 1
    case Branch(_, left, right) => 1 + math.max(left.depth, right.depth)

  def inOrder: List[A] = this match
    case Leaf(value)                => List(value)
    case Branch(value, left, right) =>
      left.inOrder ++ List(value) ++ right.inOrder

  def preOrder: List[A] = this match
    case Leaf(value)                => List(value)
    case Branch(value, left, right) =>
      List(value) ++ left.preOrder ++ right.preOrder

  def postOrder: List[A] = this match
    case Leaf(value)                => List(value)
    case Branch(value, left, right) =>
      left.postOrder ++ right.postOrder ++ List(value)

  def map[B](f: A => B): Tree[B] = this match
    case Leaf(value)                => Leaf(f(value))
    case Branch(value, left, right) =>
      Branch(f(value), left.map(f), right.map(f))

final case class Leaf[A](value: A) extends Tree[A]
final case class Branch[A](value: A, left: Tree[A], right: Tree[A])
    extends Tree[A]
