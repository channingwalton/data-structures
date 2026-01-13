final class HashMap[K, V](
    initialCapacity: Int = 128,
    loadFactor: Float = 0.75f
):
  require(initialCapacity > 0, "capacity must be positive")
  require(loadFactor > 0 && loadFactor < 1, "loadFactor must be in (0, 1)")

  private var capacity: Int = initialCapacity
  private var keys: Array[AnyRef] = new Array[AnyRef](capacity)
  private var values: Array[AnyRef] = new Array[AnyRef](capacity)
  private var entries: Int = 0

  def isEmpty: Boolean = entries == 0
  def size: Int = entries

  def get(k: K): Option[V] =
    var pos = index(k)
    val start = pos
    while keys(pos) != null && !containsKeyAt(k, pos) do
      pos = (pos + 1) % capacity
      if pos == start then return None
    if keys(pos) == null then None
    else Some(values(pos).asInstanceOf[V])

  def contains(k: K): Boolean =
    get(k).isDefined

  private def index(key: K): Int = {
    var h = key.hashCode()
    h = h ^ (h >>> 16) // Mix high bits into low bits
    h = (h & 0x7fffffff) % capacity // Make positive and get index
    h
  }

  private def containsKeyAt(k: K, pos: Int): Boolean =
    keys(pos) == k

  def remove(k: K): Option[V] =
    var pos = index(k)
    val start = pos
    while keys(pos) != null && !containsKeyAt(k, pos) do
      pos = (pos + 1) % capacity
      if pos == start then return None
    if keys(pos) != null && containsKeyAt(k, pos) then
      val oldValue = values(pos).asInstanceOf[V]
      keys(pos) = null
      values(pos) = null
      entries = entries - 1
      rehashCluster(pos)
      Some(oldValue)
    else None

  private def rehashCluster(removedPos: Int): Unit =
    var pos = (removedPos + 1) % capacity
    while keys(pos) != null do
      val k = keys(pos).asInstanceOf[K]
      val v = values(pos).asInstanceOf[V]
      keys(pos) = null
      values(pos) = null
      entries = entries - 1
      val _ = put(k, v)
      pos = (pos + 1) % capacity

  def put(k: K, v: V): Option[V] =
    var pos = index(k)
    val start = pos
    while keys(pos) != null && !containsKeyAt(k, pos) do
      pos = (pos + 1) % capacity
      if pos == start then
        throw new IllegalStateException(
          "HashMap is full - this should not happen"
        )
    val isUpdate = keys(pos) != null
    if isUpdate then
      val oldValue = values(pos).asInstanceOf[V]
      values(pos) = v.asInstanceOf[AnyRef]
      Some(oldValue)
    else
      keys(pos) = k.asInstanceOf[AnyRef]
      values(pos) = v.asInstanceOf[AnyRef]
      entries = entries + 1
      rebalance()
      None

  def keySet: Set[K] =
    val builder = Set.newBuilder[K]
    for k <- keys if k != null do builder += k.asInstanceOf[K]
    builder.result()

  def iterator: Iterator[(K, V)] = new Iterator[(K, V)]:
    private var idx = 0
    private def advanceToNextEntry(): Unit =
      while idx < capacity && keys(idx) == null do idx += 1

    advanceToNextEntry()

    def hasNext: Boolean = idx < capacity

    def next(): (K, V) =
      if !hasNext then
        throw new NoSuchElementException("next on empty iterator")
      val result = (keys(idx).asInstanceOf[K], values(idx).asInstanceOf[V])
      idx += 1
      advanceToNextEntry()
      result

  private def rebalance(): Unit =
    if entries >= capacity * loadFactor then
      val oldKeys = keys
      val oldValues = values
      capacity = capacity * 2
      entries = 0
      keys = new Array[AnyRef](capacity)
      values = new Array[AnyRef](capacity)
      for i <- oldKeys.indices do
        if oldKeys(i) != null then {
          val _ = put(oldKeys(i).asInstanceOf[K], oldValues(i).asInstanceOf[V])
        }

  override def toString: String =
    keys.indices
      .filter(i => keys(i) != null)
      .map(i => s"${keys(i)} -> ${values(i)}")
      .mkString("HashMap(", ", ", ")")

object HashMap:
  def empty[K, V]: HashMap[K, V] = HashMap()
