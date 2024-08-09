import scala.reflect.ClassTag

// a circular queue
final class Queue[A: ClassTag](maxLength: Int):
  assert(maxLength > 0, "maxLength must be > 0")
  private val queue = new Array[A](maxLength)
  private var front: Int = -1
  private var rear: Int = -1

  def empty: Boolean = front == -1

  def enqueue(a: A): Queue[A] =
    if (!empty && (rear + 1) % maxLength == front) then
      throw new IllegalStateException("Queue is full")

    if empty then { front = 0; rear = 0 }
    else rear = (rear + 1) % maxLength
    queue(rear) = a
    this

  def dequeue(): Option[A] =
    if empty then None
    else
      val res = queue(front)
      if (front == rear) then
        front = -1
        rear = -1
      else front = (front + 1) % maxLength

      Some(res)

  override def toString: String =
    s"Front: $front, Rear: $rear, Queue: ${queue.mkString(", ")}"
