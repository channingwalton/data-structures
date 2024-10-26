sealed trait LL[+A]:
  def headOption: Option[A]
  def ::[S >: A](a: S): LL[S]
  def tail: LL[A]
  def foldLeft[B](z: B)(f: (B, A) => B): B
  def size: Int

case object LLNil extends LL[Nothing]:
  override def headOption: Option[Nothing] = None
  override def ::[S >: Nothing](a: S): LL[S] = LL(a)
  override def tail: LL[Nothing] = this
  override def foldLeft[B](z: B)(f: (B, Nothing) => B): B = z
  override def size: Int = 0

case object LL:

  private case class Cons[+A](a: A, tailLL: LL[A]) extends LL[A]:
    override def headOption: Option[A] = Some(a)
    override def ::[S >: A](b: S): LL[S] = Cons(b, this)
    override def tail: LL[A] = tailLL
    override def foldLeft[B](z: B)(f: (B, A) => B): B =
      tailLL.foldLeft(f(z, a))(f)
    override def size: Int = 1 + tail.size

  def apply[A](a: A): LL[A] = Cons(a, LLNil)
