/** Reads a private field of an object under test, so that a test can compare
  * its internal state with the state of a Quint spec.
  */
object PrivateField:
  def read[A](obj: AnyRef, name: String): A =
    val field = obj.getClass.getDeclaredFields
      .find(f => f.getName == name || f.getName.endsWith("$$" + name))
      .getOrElse(
        throw NoSuchFieldException(s"${obj.getClass.getName}.$name")
      )
    field.setAccessible(true)
    field.get(obj).asInstanceOf[A]
