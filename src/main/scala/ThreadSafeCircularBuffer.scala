import scala.reflect.ClassTag

@annotation.nowarn("msg=unused")
final class ThreadSafeCircularBuffer[A: ClassTag](val capacity: Int):
  assert(capacity > 0, "capacity must be > 0")

  private val buffer = new Array[A](capacity)
  private var front: Int = 0
  private var rear: Int = 0
  private var currentSize: Int = if (capacity > 0) 0 else 0

  def isEmpty: Boolean = synchronized { currentSize == 0 }
  def size: Int = synchronized { currentSize }

  def enqueue(item: A): Either[String, ThreadSafeCircularBuffer[A]] =
    synchronized {
      if (currentSize == capacity) Left("Buffer is full")
      else {
        buffer(rear) = item
        rear = (rear + 1) % capacity
        currentSize += 1
        Right(this)
      }
    }

  def dequeue(): Option[A] = synchronized {
    if (currentSize == 0) None
    else {
      val item = buffer(front)
      front = (front + 1) % capacity
      currentSize -= 1
      Some(item)
    }
  }
