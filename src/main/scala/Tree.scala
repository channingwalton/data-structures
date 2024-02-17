sealed trait Tree[+A]:
  def value: A

  def depth: Int = this match
    case Leaf(_)                => 1
    case Branch(_, left, right) => 1 + math.max(left.depth, right.depth)

final case class Leaf[A](value: A) extends Tree[A]
final case class Branch[A](value: A, left: Tree[A], right: Tree[A])
    extends Tree[A]
