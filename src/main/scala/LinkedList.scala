sealed trait LL[+A]:
  def headOption: Option[A]
  def ::[S >: A](a: S): LL[S]
  def tail: LL[A]

  def foldLeft[B](z: B)(f: (B, A) => B): B =
    var acc = z
    var current: LL[A] = this
    while (current ne LLNil) {
      acc = f(acc, current.headOption.get)
      current = current.tail
    }
    acc

  def size: Int = foldLeft(0)((acc, _) => acc + 1)

  def iterator: Iterator[A] = new Iterator[A]:
    private var current: LL[A] = LL.this
    def hasNext: Boolean = current ne LLNil
    def next(): A =
      val elem = current.headOption.get
      current = current.tail
      elem

case object LLNil extends LL[Nothing]:
  override def headOption: Option[Nothing] = None
  override def ::[S >: Nothing](a: S): LL[S] = LL(a)
  override def tail: LL[Nothing] = this

case object LL:

  private case class Cons[+A](a: A, tailLL: LL[A]) extends LL[A]:
    override def headOption: Option[A] = Some(a)
    override def ::[S >: A](b: S): LL[S] = Cons(b, this)
    override def tail: LL[A] = tailLL

  def apply[A](a: A): LL[A] = Cons(a, LLNil)
