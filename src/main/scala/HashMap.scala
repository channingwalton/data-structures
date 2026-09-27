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
  private var rehashing: Boolean = false

  def isEmpty: Boolean = entries == 0
  def size: Int = entries

  /** Linear-probe to find the slot for key `k`. Returns the position of either
    * the matching key or the first empty slot. Returns -1 if the table is full
    * with no match (should not happen due to load factor).
    */
  private def probe(k: K): Int =
    require(k != null, "null keys are not supported")
    val start = index(k)
    var pos = start
    while keys(pos) != null && keys(pos) != k do
      pos = (pos + 1) % capacity
      if pos == start then return -1
    pos

  def get(k: K): Option[V] =
    val pos = probe(k)
    if pos == -1 || keys(pos) == null then None
    else Some(values(pos).asInstanceOf[V])

  def contains(k: K): Boolean =
    get(k).isDefined

  private def index(key: K): Int =
    val hash = key.##
    val h = hash ^ (hash >>> 16)
    (h & 0x7fffffff) % capacity

  def remove(k: K): Option[V] =
    val pos = probe(k)
    if pos == -1 || keys(pos) == null then None
    else
      val oldValue = values(pos).asInstanceOf[V]
      keys(pos) = null
      values(pos) = null
      entries -= 1
      rehashCluster(pos)
      Some(oldValue)

  private def rehashCluster(removedPos: Int): Unit =
    val toReinsert = scala.collection.mutable.ArrayBuffer.empty[(K, V)]
    var pos = (removedPos + 1) % capacity
    while keys(pos) != null do
      toReinsert += ((keys(pos).asInstanceOf[K], values(pos).asInstanceOf[V]))
      keys(pos) = null
      values(pos) = null
      entries -= 1
      pos = (pos + 1) % capacity
    rehashing = true
    toReinsert.foreach((k, v) => put(k, v))
    rehashing = false

  def put(k: K, v: V): Option[V] =
    val pos = probe(k)
    if pos == -1 then
      throw new IllegalStateException(
        "HashMap is full - this should not happen"
      )
    if keys(pos) != null then
      val oldValue = values(pos).asInstanceOf[V]
      values(pos) = v.asInstanceOf[AnyRef]
      Some(oldValue)
    else
      keys(pos) = k.asInstanceOf[AnyRef]
      values(pos) = v.asInstanceOf[AnyRef]
      entries += 1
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
    if !rehashing && entries >= capacity * loadFactor then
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
