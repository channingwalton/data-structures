/** Replays the traces of quint/HashMap.qnt on the real HashMap. After each step
  * it checks that the result of the call and the private fields equal the state
  * of the spec, and that `get`, `keySet` and `size` agree with the abstract map
  * of the spec.
  *
  * quint/generate-traces.sh writes the traces.
  */
class HashMapTraceSuite extends munit.FunSuite:

  /** The load factor of the instance HashMapSmall in quint/HashMap.qnt:
    * LOAD_FACTOR_NUM / LOAD_FACTOR_DEN = 3 / 4.
    */
  private val LoadFactor = 0.75f

  /** The table fields. `None` is a free slot (null key). */
  private final case class Table(
      capacity: Int,
      entries: Int,
      slots: List[Option[(Int, Int)]]
  )

  private def specTable(state: ItfState): Table =
    val table = state.variable("table")
    Table(
      capacity = Itf.int(Itf.field(table, "capacity")),
      entries = Itf.int(Itf.field(table, "entries")),
      slots = Itf.list(Itf.field(table, "slots")).map { slot =>
        Itf.variant(slot) match
          case ("Used", entry) =>
            Some(
              Itf.int(Itf.field(entry, "key")) ->
                Itf.int(Itf.field(entry, "value"))
            )
          case _ => None
      }
    )

  private def scalaTable(map: HashMap[Int, Int]): Table =
    val keys = PrivateField.read[Array[AnyRef]](map, "keys")
    val values = PrivateField.read[Array[AnyRef]](map, "values")
    Table(
      capacity = PrivateField.read[Int](map, "capacity"),
      entries = PrivateField.read[Int](map, "entries"),
      slots = keys.indices.toList.map { i =>
        Option(keys(i)).map(key =>
          key.asInstanceOf[Integer].intValue ->
            values(i).asInstanceOf[Integer].intValue
        )
      }
    )

  /** The abstract map of the spec. */
  private def specModel(state: ItfState): Map[Int, Int] =
    Itf
      .map(state.variable("model"))
      .map((k, v) => Itf.int(k) -> Itf.int(v))
      .toMap

  /** The result of the call in the spec's model of the code. */
  private def specResult(state: ItfState): Option[Int] =
    val (_, call) = Itf.variant(state.variable("lastCall"))
    Itf.option(Itf.field(call, "impl")).map(Itf.int)

  private val traces = Itf.loadAll("/quint-traces/hashmap")

  test("the Quint traces exist") {
    assert(traces.nonEmpty)
  }

  traces.foreach { (file, states) =>
    test(s"HashMap follows the Quint trace $file") {
      val initial = specTable(states.head)
      val map = HashMap[Int, Int](initial.capacity, LoadFactor)
      assertEquals(scalaTable(map), initial, "state 0")
      val keysInTrace = states.drop(1).map(s => Itf.int(s.pick("k"))).toSet

      states.zipWithIndex.drop(1).foreach { (state, index) =>
        val clue = s"state $index, after ${state.action}"
        val k = Itf.int(state.pick("k"))
        val result = state.action match
          case "putAction"    => map.put(k, Itf.int(state.pick("v")))
          case "removeAction" => map.remove(k)
          case _              => fail(s"$clue: unknown action")
        assertEquals(result, specResult(state), clue)
        assertEquals(scalaTable(map), specTable(state), clue)

        val model = specModel(state)
        keysInTrace.foreach { key =>
          assertEquals(map.get(key), model.get(key), s"$clue: get($key)")
        }
        assertEquals(map.keySet, model.keySet, clue)
        assertEquals(map.size, model.size, clue)
      }
    }
  }
