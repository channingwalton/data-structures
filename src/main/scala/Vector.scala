import scala.reflect.ClassTag

case class Vector[A: ClassTag](
    private val elements: Array[A],
    private val actualSize: Int
) {
  def isEmpty: Boolean = actualSize == 0

  def size: Int = actualSize

  def append(element: A): Vector[A] = {
    if (actualSize < elements.length) {
      // Create new array with same capacity, copy existing elements + new element
      val newElements = Array.ofDim[A](elements.length)
      Array.copy(elements, 0, newElements, 0, actualSize)
      newElements(actualSize) = element
      Vector(newElements, actualSize + 1)
    } else {
      val newCapacity = math.max(8, elements.length * 2)
      val newElements = Array.ofDim[A](newCapacity)
      Array.copy(elements, 0, newElements, 0, actualSize)
      newElements(actualSize) = element
      Vector(newElements, actualSize + 1)
    }
  }

  def prepend(element: A): Vector[A] = {
    if (actualSize < elements.length) {
      val newElements = elements.clone()
      Array.copy(newElements, 0, newElements, 1, actualSize)
      newElements(0) = element
      Vector(newElements, actualSize + 1)
    } else {
      val newCapacity = math.max(8, elements.length * 2)
      val newElements = Array.ofDim[A](newCapacity)
      Array.copy(elements, 0, newElements, 1, actualSize)
      newElements(0) = element
      Vector(newElements, actualSize + 1)
    }
  }

  def get(index: Int): Option[A] =
    if (index >= 0 && index < actualSize)
      Some(elements(index))
    else
      None

  def map[B: ClassTag](f: A => B): Vector[B] = {
    val newElements = Array.ofDim[B](actualSize)
    var i = 0
    while (i < actualSize) {
      newElements(i) = f(elements(i))
      i += 1
    }
    Vector(newElements, actualSize)
  }

  def foldLeft[B](z: B)(f: (B, A) => B): B = {
    var acc = z
    var i = 0
    while (i < actualSize) {
      acc = f(acc, elements(i))
      i += 1
    }
    acc
  }

  def filter(p: A => Boolean): Vector[A] = {
    val temp = Array.ofDim[A](actualSize)
    var count = 0
    var i = 0
    while (i < actualSize) {
      if (p(elements(i))) {
        temp(count) = elements(i)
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
      val elem = elements(index)
      index += 1
      elem
    }
  }
}

object Vector {
  def empty[A: ClassTag]: Vector[A] = Vector(Array.ofDim[A](8), 0)
}
