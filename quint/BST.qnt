// -*- mode: Bluespec; -*-
/**
 * Immutable binary search tree with `insert` and `search`.
 *
 * Source: src/main/scala/BST.scala
 *
 * Quint has no recursive types, so the tree is a map from a path to a node.
 * A path is the list of turns from the root (`L` or `R`), and the root is
 * `List()`. A path with no node is `BST.Empty()`.
 *
 * `insert` and `search` recurse down one path. Quint has no recursion, so
 * `descend` repeats one comparison step a bounded number of times: one more
 * than the number of nodes, which is more than any path needs.
 *
 * The Scala `insert` copies the nodes on the path and shares the rest with
 * the old tree. In a model with value semantics the old tree cannot change
 * anyway, so the model does not show the sharing.
 *
 * The abstract specification is a separate map from key to value.
 */
module BST {
  type Option[a] = Some(a) | None

  const KEYS: Set[int]
  const VALUES: Set[int]

  type Dir = L | R
  type Path = List[Dir]
  type Node = { key: int, value: int }
  type BSTRep = Path -> Node

  /// The most recent operation. It lets an observation show that each case fired.
  type Op = NoOp | InsertedNewKey | UpdatedExistingKey

  var bst: BSTRep
  /// The abstract map.
  var model: int -> int
  var lastOp: Op

  // ---------------------------------------------------------------- functional layer

  pure def max(a: int, b: int): int = if (a > b) a else b

  /// The path where the recursion of `insert` and `search` stops: the node
  /// with key k, or the `Empty()` where k belongs.
  pure def descend(t: BSTRep, k: int): Path =
    range(0, t.keys().size() + 1).foldl({ path: List(), done: false }, (s, _) =>
      if (s.done or not(t.keys().contains(s.path))) { ...s, done: true }
      else {
        val n = t.get(s.path)
        if (k < n.key) { ...s, path: s.path.append(L) }
        else if (k > n.key) { ...s, path: s.path.append(R) }
        else { ...s, done: true }
      }).path

  /// At `Empty()`, a new `Node(key, value, Empty, Empty)`. At the node with the
  /// key, `n.copy(value = value)`.
  pure def implInsert(t: BSTRep, k: int, v: int): BSTRep =
    t.put(descend(t, k), { key: k, value: v })

  pure def implSearch(t: BSTRep, k: int): Option[int] = {
    val p = descend(t, k)
    if (t.keys().contains(p)) Some(t.get(p).value) else None
  }

  pure def specGet(m: int -> int, k: int): Option[int] =
    if (m.keys().contains(k)) Some(m.get(k)) else None

  pure def isProperPrefix(p: Path, q: Path): bool =
    p.length() < q.length() and q.slice(0, p.length()) == p

  pure def inSubtree(q: Path, p: Path, d: Dir): bool =
    q == p.append(d) or isProperPrefix(p.append(d), q)

  pure def longestPath(t: BSTRep): int =
    t.keys().fold(0, (m, p) => max(m, p.length()))

  // ---------------------------------------------------------------- state machine

  /// `BST.empty`
  action init = all {
    bst' = Map(),
    model' = Map(),
    lastOp' = NoOp,
  }

  action insert(k: int, v: int): bool = all {
    bst' = implInsert(bst, k, v),
    model' = model.put(k, v),
    lastOp' = if (model.keys().contains(k)) UpdatedExistingKey else InsertedNewKey,
  }

  action step = {
    nondet k = KEYS.oneOf()
    nondet v = VALUES.oneOf()
    insert(k, v)
  }

  // ---------------------------------------------------------------- invariants

  /// Every node except the root has a parent.
  invariant isTree: bool =
    bst.keys().forall(p => p == List() or bst.keys().contains(p.slice(0, p.length() - 1)))

  /// The search-tree property: every key in the left subtree of a node is
  /// smaller than its key, and every key in the right subtree is larger.
  invariant searchTreeOrder: bool =
    bst.keys().forall(p => bst.keys().forall(q => and {
      inSubtree(q, p, L) implies bst.get(q).key < bst.get(p).key,
      inSubtree(q, p, R) implies bst.get(q).key > bst.get(p).key,
    }))

  /// The tree holds exactly the abstract map, with one node for each key.
  invariant abstraction: bool = and {
    bst.keys().size() == model.keys().size(),
    bst.keys().forall(p => specGet(model, bst.get(p).key) == Some(bst.get(p).value)),
  }

  /// `search` finds every key of the abstract map, and no other key. The
  /// extra keys are below, between and above the keys of the model.
  invariant searchAgrees: bool =
    KEYS.union(KEYS.map(k => k + 100)).union(Set(-100)).forall(k => implSearch(bst, k) == specGet(model, k))

  // ---------------------------------------------------------------- observations

  observation insertedNewKey: bool = lastOp == InsertedNewKey
  observation updatedExistingKey: bool = lastOp == UpdatedExistingKey
  /// A path of three or more turns, for example after sorted inserts.
  observation deepTree: bool = longestPath(bst) >= 3
  observation rootHasTwoChildren: bool =
    bst.keys().contains(List(L)) and bst.keys().contains(List(R))
}

module BSTSmall {
  import BST(KEYS = 1.to(5), VALUES = Set(10, 20)).*
}
