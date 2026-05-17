sealed trait BST[K, +V]:
  def insert[V1 >: V](key: K, value: V1)(using Ordering[K]): BST[K, V1] =
    this match
      case BST.Empty() => BST.Node(key, value, BST.empty, BST.empty)
      case n @ BST.Node(k, _, l, r) =>
        val ord = summon[Ordering[K]]
        val cmp = ord.compare(key, k)
        if cmp < 0 then n.copy(left = l.insert(key, value))
        else if cmp > 0 then n.copy(right = r.insert(key, value))
        else n.copy(value = value)

  def search(key: K)(using Ordering[K]): Option[V] =
    this match
      case BST.Empty()          => None
      case BST.Node(k, v, l, r) =>
        val cmp = summon[Ordering[K]].compare(key, k)
        if cmp < 0 then l.search(key)
        else if cmp > 0 then r.search(key)
        else Some(v)

object BST:
  final case class Empty[K]() extends BST[K, Nothing]
  final case class Node[K, V](
      key: K,
      value: V,
      left: BST[K, V],
      right: BST[K, V]
  ) extends BST[K, V]

  def empty[K, V]: BST[K, V] = Empty()
