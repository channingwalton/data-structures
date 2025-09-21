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
}

object Vector {
  def empty[A: ClassTag]: Vector[A] = Vector(Array.ofDim[A](8), 0)
}
