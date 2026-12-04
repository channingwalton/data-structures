// -*- mode: Bluespec; -*-
/**
 * Immutable full binary tree: `Leaf(value)` or `Branch(value, left, right)`.
 *
 * Source: src/main/scala/Tree.scala
 *
 * Quint has no recursive types, so the tree is a map from a path to a value.
 * A path is the list of turns from the root (`L` or `R`), and the root is
 * `List()`. A node with no children is a `Leaf`; a node with two children is
 * a `Branch`.
 *
 * Quint has no recursion either. The Scala methods are recursive on Leaf and
 * Branch, so the model computes them with `bottomUp`, a fold that visits the
 * deepest level first and gives each branch the results of its children.
 * The traversals are then checked against independent definitions, which
 * order the paths directly.
 *
 * The client builds a tree from one leaf with `expand`, which turns a leaf
 * into a branch with two new leaves. That reaches every full binary tree up
 * to MAX_DEPTH. The client can also replace the tree with `map(f)`.
 */
module Tree {
  /// The values at the nodes.
  const VALUES: Set[int]
  /// The largest `depth` (a leaf has depth 1).
  const MAX_DEPTH: int

  type Dir = L | R
  type Path = List[Dir]
  type TreeRep = Path -> int

  /// The functions that `map` can apply.
  type Fn = AddOne | Double

  /// The traversal orders.
  type Order = PreOrder | InOrder | PostOrder

  /// The most recent operation. It lets an observation show that each action fired.
  type Op = NoOp | ExpandOp | MapOp

  var tree: TreeRep
  var lastOp: Op

  // ---------------------------------------------------------------- functional layer

  pure def max(a: int, b: int): int = if (a > b) a else b

  pure def applyFn(f: Fn, a: int): int =
    match f {
      | AddOne => a + 1
      | Double => a * 2
    }

  pure def isLeaf(t: TreeRep, p: Path): bool = not(t.keys().contains(p.append(L)))

  pure def longestPath(t: TreeRep): int =
    t.keys().fold(0, (m, p) => max(m, p.length()))

  /// The Scala recursion `this match { case Leaf(v) => leaf(v); case Branch(v, l, r) => branch(v, l.f, r.f) }`.
  /// The fold visits the deepest level first, so the results of the children
  /// exist before their parent needs them.
  pure def bottomUp(t: TreeRep, leaf: (int) => a, branch: (int, a, a) => a): a = {
    val deepest = longestPath(t)
    val results = range(0, deepest + 1).foldl(Map(), (acc, i) =>
      t.keys().filter(p => p.length() == deepest - i).fold(acc, (done, p) =>
        done.put(p,
          if (isLeaf(t, p)) leaf(t.get(p))
          else branch(t.get(p), done.get(p.append(L)), done.get(p.append(R))))))
    results.get(List())
  }

  pure def depth(t: TreeRep): int =
    bottomUp(t, _ => 1, (_, l, r) => 1 + max(l, r))

  pure def inOrder(t: TreeRep): List[int] =
    bottomUp(t, v => List(v), (v, l, r) => l.concat(List(v)).concat(r))

  pure def preOrder(t: TreeRep): List[int] =
    bottomUp(t, v => List(v), (v, l, r) => List(v).concat(l).concat(r))

  pure def postOrder(t: TreeRep): List[int] =
    bottomUp(t, v => List(v), (v, l, r) => l.concat(r).append(v))

  /// `map(f)` applies f at every node and keeps the shape.
  pure def mapTree(t: TreeRep, f: Fn): TreeRep =
    t.keys().mapBy(p => applyFn(f, t.get(p)))

  pure def expandLeaf(t: TreeRep, p: Path, leftValue: int, rightValue: int): TreeRep =
    t.put(p.append(L), leftValue).put(p.append(R), rightValue)

  // The independent definitions of the traversals.

  pure def isProperPrefix(p: Path, q: Path): bool =
    p.length() < q.length() and q.slice(0, p.length()) == p

  /// The first index where two paths turn differently. Neither path is a prefix of the other.
  pure def firstDifference(p: Path, q: Path): int =
    range(0, p.length()).foldl(-1, (found, i) =>
      if (found != -1) found else if (p[i] != q[i]) i else -1)

  /// True when the order visits path p before path q, for p != q. The left
  /// subtree is always before the right subtree. The orders differ only in
  /// where a node goes relative to its own subtrees.
  pure def visitsBefore(order: Order, p: Path, q: Path): bool =
    if (isProperPrefix(p, q))
      match order {
        | PreOrder => true
        | InOrder => q[p.length()] == R
        | PostOrder => false
      }
    else if (isProperPrefix(q, p))
      match order {
        | PreOrder => false
        | InOrder => p[q.length()] == L
        | PostOrder => true
      }
    else p[firstDifference(p, q)] == L

  /// The values in the order, from the rank of each path: the number of paths before it.
  pure def specTraversal(t: TreeRep, order: Order): List[int] = {
    val paths = t.keys()
    val rank = paths.mapBy(p => paths.filter(q => q != p and visitsBefore(order, q, p)).size())
    range(0, paths.size()).foldl(List(), (acc, r) =>
      acc.append(t.get(paths.filter(p => rank.get(p) == r).getOnlyElement())))
  }

  // ---------------------------------------------------------------- state machine

  /// `Leaf(v)`
  action init = {
    nondet v = VALUES.oneOf()
    all {
      tree' = Map(List() -> v),
      lastOp' = NoOp,
    }
  }

  /// Replace the leaf at p with `Branch(value, Leaf(leftValue), Leaf(rightValue))`.
  action expand(p: Path, leftValue: int, rightValue: int): bool = all {
    isLeaf(tree, p),
    p.length() + 2 <= MAX_DEPTH,
    tree' = expandLeaf(tree, p, leftValue, rightValue),
    lastOp' = ExpandOp,
  }

  action mapAction(f: Fn): bool = all {
    tree' = mapTree(tree, f),
    lastOp' = MapOp,
  }

  action step = {
    nondet p = tree.keys().oneOf()
    nondet leftValue = VALUES.oneOf()
    nondet rightValue = VALUES.oneOf()
    nondet f = Set(AddOne, Double).oneOf()
    any {
      expand(p, leftValue, rightValue),
      mapAction(f),
    }
  }

  // ---------------------------------------------------------------- invariants

  /// The root exists, every other node has a parent, and every node has no
  /// children or two children.
  invariant isFullBinaryTree: bool = and {
    tree.keys().contains(List()),
    tree.keys().forall(p =>
      p == List() or tree.keys().contains(p.slice(0, p.length() - 1))),
    tree.keys().forall(p =>
      tree.keys().contains(p.append(L)) iff tree.keys().contains(p.append(R))),
  }

  invariant depthIsLongestPathPlusOne: bool = depth(tree) == longestPath(tree) + 1

  invariant inOrderAgrees: bool = inOrder(tree) == specTraversal(tree, InOrder)
  invariant preOrderAgrees: bool = preOrder(tree) == specTraversal(tree, PreOrder)
  invariant postOrderAgrees: bool = postOrder(tree) == specTraversal(tree, PostOrder)

  /// A full binary tree of depth d has between 2d - 1 and 2^d - 1 nodes, and an odd number of them.
  invariant sizeBounds: bool = {
    val n = tree.keys().size()
    val d = depth(tree)
    and { 2 * d - 1 <= n, n <= 2^d - 1, n % 2 == 1 }
  }

  /// `map` keeps the shape, and mapping then traversing is traversing then mapping.
  invariant mapCommutesWithInOrder: bool =
    Set(AddOne, Double).forall(f => and {
      mapTree(tree, f).keys() == tree.keys(),
      inOrder(mapTree(tree, f)) == inOrder(tree).foldl(List(), (acc, v) => acc.append(applyFn(f, v))),
    })

  // ---------------------------------------------------------------- observations

  observation reachedMaxDepth: bool = depth(tree) == MAX_DEPTH
  /// One subtree of the root is a leaf and the other is deeper.
  observation unbalanced: bool =
    tree.keys().contains(List(L)) and isLeaf(tree, List(L)) and not(isLeaf(tree, List(R)))
  observation mapFired: bool = lastOp == MapOp and tree.keys().size() > 1
}

module TreeSmall {
  import Tree(VALUES = Set(1, 2, 3), MAX_DEPTH = 4).*
}
