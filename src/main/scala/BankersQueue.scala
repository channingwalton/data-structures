// Okasaki's banker's queue: a purely functional FIFO queue.
//
// Elements are enqueued onto `rear` and dequeued from the head of `front`.
// The invariant rearLen <= frontLen is restored after every operation by
// moving the reversed rear to the back of the front, so `front` is empty only
// when the whole queue is. Because `front` is a LazyList, that reversal is
// suspended until dequeues reach it; by the time it is forced, enough cheap
// operations have happened to pay for it, giving amortised O(1) enqueue and
// dequeue even when old versions of the queue are reused (persistence).
final class BankersQueue[+A] private (
    frontLen: Int,
    front: LazyList[A],
    rearLen: Int,
    rear: List[A]
):
  def isEmpty: Boolean = frontLen == 0

  def size: Int = frontLen + rearLen

  def enqueue[A1 >: A](a: A1): BankersQueue[A1] =
    BankersQueue.rebalance(frontLen, front, rearLen + 1, a :: rear)

  def peek: Option[A] = front.headOption

  def dequeue: Option[(A, BankersQueue[A])] =
    if isEmpty then None
    else
      val rest =
        BankersQueue.rebalance(frontLen - 1, front.tail, rearLen, rear)
      Some((front.head, rest))

  def toList: List[A] = front.toList ++ rear.reverse

  override def toString: String = toList.mkString("BankersQueue(", ", ", ")")

object BankersQueue:
  def empty[A]: BankersQueue[A] = new BankersQueue(0, LazyList.empty, 0, Nil)

  def apply[A](as: A*): BankersQueue[A] = as.foldLeft(empty[A])(_.enqueue(_))

  private def rebalance[A](
      frontLen: Int,
      front: LazyList[A],
      rearLen: Int,
      rear: List[A]
  ): BankersQueue[A] =
    if rearLen <= frontLen then new BankersQueue(frontLen, front, rearLen, rear)
    // lazyAppendedAll takes the suffix by name, so the reverse is suspended
    else
      new BankersQueue(
        frontLen + rearLen,
        front.lazyAppendedAll(rear.reverse),
        0,
        Nil
      )
