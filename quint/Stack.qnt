// -*- mode: Bluespec; -*-
/**
 * Mutable stack on top of the immutable linked list `LL`.
 *
 * Source: src/main/scala/Stack.scala (uses src/main/scala/LinkedList.scala)
 *
 * The state mirrors the Scala field `stack: LL[A]`, top first. The abstract
 * specification is a separate list in push order (bottom first): push adds
 * at the end and pop takes from the end. Each pop records the result from the
 * implementation and the result from the abstract stack, and an invariant
 * says that they agree.
 *
 * `pop` is total: on an empty stack it returns None, and `LLNil.tail` leaves
 * the stack empty.
 */
module Stack {
  import LinkedListOps.* from "./LinkedList"

  /// The values that a client can push.
  const VALUES: Set[int]

  type PopResult =
    | NoPop
    | Popped({ impl: Option[int], spec: Option[int] })

  /// The Scala field `stack`, top first.
  var stack: List[int]
  /// The abstract stack, bottom first.
  var model: List[int]
  /// The results of the most recent pop.
  var lastPop: PopResult

  // ---------------------------------------------------------------- functional layer

  /// `stack = a :: stack`
  pure def implPush(s: List[int], a: int): List[int] = llCons(a, s)

  /// `val res = stack.headOption; stack = stack.tail; res`
  pure def implPop(s: List[int]): { result: Option[int], next: List[int] } =
    { result: llHeadOption(s), next: llTail(s) }

  pure def specTop(m: List[int]): Option[int] =
    if (m.length() == 0) None else Some(m[m.length() - 1])

  pure def specPop(m: List[int]): List[int] =
    if (m.length() == 0) m else m.slice(0, m.length() - 1)

  pure def reverse(l: List[int]): List[int] =
    l.foldl(List(), (acc, a) => List(a).concat(acc))

  // ---------------------------------------------------------------- state machine

  action init = all {
    stack' = List(),
    model' = List(),
    lastPop' = NoPop,
  }

  action push(a: int): bool = all {
    stack' = implPush(stack, a),
    model' = model.append(a),
    lastPop' = lastPop,
  }

  action pop: bool = {
    val r = implPop(stack)
    all {
      stack' = r.next,
      model' = specPop(model),
      lastPop' = Popped({ impl: r.result, spec: specTop(model) }),
    }
  }

  action step = {
    nondet a = VALUES.oneOf()
    any {
      push(a),
      pop,
    }
  }

  // ---------------------------------------------------------------- invariants

  /// The linked list holds the abstract stack, top first.
  invariant abstraction: bool = reverse(stack) == model

  /// Pop returns the most recent push that is not yet popped, or None.
  invariant popReturnsLastPushed: bool =
    match lastPop {
      | NoPop => true
      | Popped(p) => p.impl == p.spec
    }

  invariant peekIsTop: bool = llHeadOption(stack) == specTop(model)

  invariant sizeAgrees: bool = llSize(stack) == model.length()

  /// `isEmpty` is `stack == LLNil`.
  invariant isEmptyAgrees: bool = (stack == List()) iff (model.length() == 0)

  // ---------------------------------------------------------------- observations

  observation deepStack: bool = model.length() >= 3
  observation poppedValue: bool =
    match lastPop {
      | Popped(p) => p.impl != None
      | NoPop => false
    }
  observation poppedEmpty: bool =
    match lastPop {
      | Popped(p) => p.impl == None
      | NoPop => false
    }
}

module StackSmall {
  import Stack(VALUES = Set(1, 2, 3)).*
}
