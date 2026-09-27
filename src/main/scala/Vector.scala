import scala.reflect.ClassTag

class Vector[A: ClassTag](
    elements: Array[A],
    private val actualSize: Int
) {
  require(
    actualSize >= 0 && actualSize <= elements.length,
    "size must be within array bounds"
  )
  private val storage = elements.clone()

  def isEmpty: Boolean = actualSize == 0

  def size: Int = actualSize

  private def newArray: Array[A] =
    val capacity =
      if actualSize < storage.length then storage.length
      else math.max(8, storage.length * 2)
    Array.ofDim[A](capacity)

  def append(element: A): Vector[A] =
    val newElements = newArray
    Array.copy(storage, 0, newElements, 0, actualSize)
    newElements(actualSize) = element
    Vector(newElements, actualSize + 1)

  def prepend(element: A): Vector[A] =
    val newElements = newArray
    Array.copy(storage, 0, newElements, 1, actualSize)
    newElements(0) = element
    Vector(newElements, actualSize + 1)

  def get(index: Int): Option[A] =
    if (index >= 0 && index < actualSize)
      Some(storage(index))
    else
      None

  def map[B: ClassTag](f: A => B): Vector[B] = {
    val newElements = Array.ofDim[B](actualSize)
    var i = 0
    while (i < actualSize) {
      newElements(i) = f(storage(i))
      i += 1
    }
    Vector(newElements, actualSize)
  }

  def foldLeft[B](z: B)(f: (B, A) => B): B = {
    var acc = z
    var i = 0
    while (i < actualSize) {
      acc = f(acc, storage(i))
      i += 1
    }
    acc
  }

  def filter(p: A => Boolean): Vector[A] = {
    val temp = Array.ofDim[A](actualSize)
    var count = 0
    var i = 0
    while (i < actualSize) {
      if (p(storage(i))) {
        temp(count) = storage(i)
        count += 1
      }
      i += 1
    }
    val result = Array.ofDim[A](count)
    Array.copy(temp, 0, result, 0, count)
    Vector(result, count)
  }

  def iterator: Iterator[A] = new Iterator[A] {
    private var index = 0
    def hasNext: Boolean = index < actualSize
    def next(): A = {
      if !hasNext then
        throw new NoSuchElementException("next on empty iterator")
      val elem = storage(index)
      index += 1
      elem
    }
  }
}

object Vector {
  def apply[A: ClassTag](elements: Array[A], actualSize: Int): Vector[A] =
    new Vector(elements, actualSize)

  def empty[A: ClassTag]: Vector[A] = Vector(Array.ofDim[A](8), 0)
}
