import scala.reflect.ClassTag

// a circular queue
final class Queue[A: ClassTag](maxLength: Int):
  assert(maxLength > 0, "maxLength must be > 0")
  private val queue = new Array[A](maxLength)
  private var front: Int = 0
  private var rear: Int = 0
  private var size: Int = 0

  def empty: Boolean = size == 0

  def full: Boolean = size == maxLength

  def enqueue(a: A): Either[String, Queue[A]] =
    if full then Left("Queue is full")
    else
      queue(rear) = a
      rear = (rear + 1) % maxLength
      size += 1
      Right(this)

  def dequeue(): Option[A] =
    if empty then None
    else
      val res = queue(front)
      queue(front) = null.asInstanceOf[A]
      front = (front + 1) % maxLength
      size -= 1
      Some(res)

  override def toString: String =
    s"Front: $front, Rear: $rear, Size: $size, Queue: ${queue.mkString(", ")}"
