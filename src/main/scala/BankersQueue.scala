// An immutable, purely functional queue (Okasaki's Banker's Queue).
//
// Elements are held in two lists: `front` in dequeue order and `rear` in
// reverse enqueue order. Enqueue prepends to `rear`, dequeue takes the head
// of `front`. When `front` would become shorter than `rear` the queue is
// rebalanced by moving the reversed `rear` onto `front`.
//
// Maintaining the invariant `front.length >= rear.length` gives amortised
// O(1) enqueue and dequeue.
final class BankersQueue[+A] private (
    private val frontLen: Int,
    private val front: List[A],
    private val rearLen: Int,
    private val rear: List[A]
):

  def isEmpty: Boolean = frontLen == 0

  def size: Int = frontLen + rearLen

  def enqueue[A1 >: A](a: A1): BankersQueue[A1] =
    BankersQueue.balance(frontLen, front, rearLen + 1, a :: rear)

  /** Removes the element at the front, returning it with the remaining queue.
    */
  def dequeue: Option[(A, BankersQueue[A])] =
    front match
      case Nil    => None
      case h :: t =>
        Some((h, BankersQueue.balance(frontLen - 1, t, rearLen, rear)))

  /** The element at the front without removing it. */
  def peek: Option[A] = front.headOption

  /** Elements in dequeue order. */
  def toList: List[A] = front ++ rear.reverse

  override def toString: String =
    s"BankersQueue(${toList.mkString(", ")})"

object BankersQueue:

  def empty[A]: BankersQueue[A] = new BankersQueue(0, Nil, 0, Nil)

  def apply[A](as: A*): BankersQueue[A] =
    as.foldLeft(empty[A])(_.enqueue(_))

  // Restores the invariant front.length >= rear.length. When rear grows
  // larger than front, front is replenished by appending the reversed rear.
  private def balance[A](
      frontLen: Int,
      front: List[A],
      rearLen: Int,
      rear: List[A]
  ): BankersQueue[A] =
    if rearLen <= frontLen then new BankersQueue(frontLen, front, rearLen, rear)
    else new BankersQueue(frontLen + rearLen, front ++ rear.reverse, 0, Nil)
