// Mutable Stack
final case class Stack[A]():

  private var stack: LL[A] = LLNil

  def pop: Option[A] =
    val res = stack.headOption
    stack = stack.tail
    res

  def push(a: A): Stack[A] =
    stack = a :: stack
    this

  def peek: Option[A] = stack.headOption

  def isEmpty: Boolean = stack == LLNil

  def size: Int = stack.foldLeft(0)((acc, _) => acc + 1)
