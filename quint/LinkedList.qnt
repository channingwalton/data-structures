// -*- mode: Bluespec; -*-
/**
 * Immutable singly linked list `LL`.
 *
 * Source: src/main/scala/LinkedList.scala
 *
 * Quint has no recursive types, so a Quint `List` stands for the chain of
 * `Cons` cells, head first. `List()` is `LLNil`.
 *
 * `foldLeft`, `size` and `iterator` are `while` loops over the cells. The
 * model repeats each loop body (`headOption.get`, then `tail`) a bounded
 * number of times, and the invariants check the loop results against the
 * Quint built-ins. A loop that does not reach `LLNil` in time gives a wrong
 * result, so the bound does not hide a fault in `tail`.
 */
module LinkedListOps {
  type Option[a] = Some(a) | None

  /// `a :: l`. `LLNil.::(a)` gives `LL(a)`, which is the same as `Cons(a, LLNil)`.
  pure def llCons(a: a, l: List[a]): List[a] = List(a).concat(l)

  pure def llHeadOption(l: List[a]): Option[a] =
    if (l.length() == 0) None else Some(l[0])

  /// `LLNil.tail` is `LLNil`, so `tail` is total.
  pure def llTail(l: List[a]): List[a] =
    if (l.length() == 0) l else l.slice(1, l.length())

  /// `headOption.get`. The loops call it only when the list is not `LLNil`.
  pure def llHeadUnsafe(l: List[a], default: a): a =
    match llHeadOption(l) {
      | Some(h) => h
      | None => default
    }

  /// The number of loop iterations that the model allows: one more than the
  /// number of cells, so a loop that never ends gives a wrong result.
  pure def llLoopBound(l: List[a]): List[int] = range(0, l.length() + 1)

  /// ```
  /// var acc = z
  /// var current = this
  /// while (current ne LLNil) { acc = f(acc, current.headOption.get); current = current.tail }
  /// ```
  pure def llFoldLeft(l: List[a], z: b, f: (b, a) => b): b =
    llLoopBound(l).foldl({ acc: z, current: l }, (s, _) =>
      if (s.current == List()) s
      else { acc: f(s.acc, llHeadUnsafe(s.current, l[0])), current: llTail(s.current) }
    ).acc

  /// `foldLeft(0)((acc, _) => acc + 1)`
  pure def llSize(l: List[a]): int = llFoldLeft(l, 0, (acc, _) => acc + 1)

  /// The elements that `iterator` yields: `next()` until `hasNext` is false.
  /// `hasNext` is `current ne LLNil`; `next()` returns the head and moves to the tail.
  pure def llIteratorElements(l: List[a]): List[a] =
    llLoopBound(l).foldl({ out: List(), current: l }, (s, _) =>
      if (s.current == List()) s
      else { out: s.out.append(llHeadUnsafe(s.current, l[0])), current: llTail(s.current) }
    ).out
}

module LinkedList {
  import LinkedListOps.*

  /// The values that a client can put in a list.
  const VALUES: Set[int]

  /// The most recent operation. It lets an observation show that each action fired.
  type Op = NoOp | ConsOp | TailOp

  /// The list that the client holds now.
  var ll: List[int]
  var lastOp: Op

  action init = all {
    ll' = List(),
    lastOp' = NoOp,
  }

  action consAction(a: int): bool = all {
    ll' = llCons(a, ll),
    lastOp' = ConsOp,
  }

  /// Total: the tail of `LLNil` is `LLNil`.
  action tailAction: bool = all {
    ll' = llTail(ll),
    lastOp' = TailOp,
  }

  action step = {
    nondet a = VALUES.oneOf()
    any {
      consAction(a),
      tailAction,
    }
  }

  // ---------------------------------------------------------------- invariants

  invariant headOptionIsFirstElement: bool =
    llHeadOption(ll) == (if (ll.length() == 0) None else Some(ll[0]))

  invariant sizeIsLength: bool = llSize(ll) == ll.length()

  invariant iteratorYieldsHeadToTail: bool = llIteratorElements(ll) == ll

  /// A fold that is not commutative shows the order of the elements.
  invariant foldLeftIsLeftToRight: bool =
    llFoldLeft(ll, 0, (acc, a) => acc * 10 + a) == ll.foldl(0, (acc, a) => acc * 10 + a)

  // ---------------------------------------------------------------- observations

  observation consFired: bool = lastOp == ConsOp and ll.length() >= 3
  observation tailOfNonEmpty: bool = lastOp == TailOp and ll.length() > 0
  observation tailOfNil: bool = lastOp == TailOp and ll.length() == 0
}

module LinkedListSmall {
  import LinkedList(VALUES = Set(1, 2, 3)).*
}
