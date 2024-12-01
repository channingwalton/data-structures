sealed trait BinarySearchTree[+A] extends Tree[A]:
  def insert[B >: A](value: B)(implicit ord: Ordering[B]): BinarySearchTree[B] =
    this match
      case EmptyTree => Node(value, EmptyTree, EmptyTree)
      case Node(v, left, right) =>
        if ord.lt(value, v) then Node(v, left.insert(value), right)
        else Node(v, left, right.insert(value))

  def find[B >: A](value: B)(implicit ord: Ordering[B]): Boolean = this match
    case EmptyTree => false
    case Node(v, left, right) =>
      if ord.equiv(value, v) then true
      else if ord.lt(value, v) then left.find(value)
      else right.find(value)

case object EmptyTree extends BinarySearchTree[Nothing]

final case class Node[A](
    value: A,
    left: BinarySearchTree[A],
    right: BinarySearchTree[A]
) extends BinarySearchTree[A]
