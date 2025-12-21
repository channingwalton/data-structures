import scala.reflect.ClassTag

final case class HashMap[K: ClassTag, V: ClassTag](
    initialCapacity: Int = 128,
    loadFactor: Float = 0.75f
):
  private var capacity: Int = initialCapacity
  private var keys: Array[Option[K]] = new Array[Option[K]](capacity)
  private var values: Array[Option[V]] = new Array[Option[V]](capacity)
  private var entries: Int = 0

  def isEmpty: Boolean = entries == 0
  def size: Int = entries

  def get(k: K): Option[V] =
    var pos = index(k)
    if values(pos) == null then None
    else
      while (!containsKeyAt(k, pos)) {
        pos = (pos + 1) % capacity
      }
      values(pos)

  private def index(key: K): Int = {
    var h = key.hashCode()
    h = h ^ (h >>> 16) // Mix high bits into low bits
    h = (h & 0x7fffffff) % capacity // Make positive and get index
    h
  }

  private def containsKeyAt(k: K, pos: Int): Boolean =
    keys(pos).contains(k)

  def remove(k: K): Unit =
    val hash = k.hashCode()
    var pos = hash % capacity
    if values(pos) != null
    then {
      while (!containsKeyAt(k, pos)) {
        pos = (pos + 1) % capacity
      }
      values(pos) = null
      keys(pos) = null
      entries = entries - 1
    }
    rebalance()

  def put(k: K, v: V): Unit =
    var pos = index(k)
    while keys(pos) != null && !containsKeyAt(k, pos) do
      pos = (pos + 1) % capacity
    val isUpdate = keys(pos) != null
    if isUpdate then values(pos) = Some(v)
    else
      keys(pos) = Some(k)
      values(pos) = Some(v)
      entries = entries + 1
      rebalance()

  def keySet: Set[K] =
    keys.collect { case Some(k) => k }.toSet

  private def rebalance(): Unit =
    if entries >= capacity * loadFactor then
      val oldKeys = keys
      val oldValues = values
      capacity = capacity * 2
      entries = 0
      keys = new Array[Option[K]](capacity)
      values = new Array[Option[V]](capacity)
      for i <- oldKeys.indices do
        if oldKeys(i) != null then put(oldKeys(i).get, oldValues(i).get)

  override def toString: String =
    keys
      .zip(values.zipWithIndex)
      .filterNot(_._1 == null)
      .mkString("HashMap(", ", ", ")")

object HashMap:
  def empty[K: ClassTag, V: ClassTag]: HashMap[K, V] = HashMap()
