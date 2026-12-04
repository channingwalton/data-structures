/** Replays the traces of quint/Queue.qnt on the real Queue. After each step it
  * checks that the result of the call and the private fields equal the state of
  * the spec.
  *
  * quint/generate-traces.sh writes the traces.
  */
class QueueTraceSuite extends munit.FunSuite:

  /** The ring buffer fields. `None` is an empty slot (null). */
  private final case class Ring(
      slots: List[Option[Int]],
      front: Int,
      rear: Int,
      size: Int
  )

  private def specRing(state: ItfState): Ring =
    val ring = state.variable("ring")
    Ring(
      slots = Itf.list(Itf.field(ring, "slots")).map { slot =>
        Itf.variant(slot) match
          case ("Full", value) => Some(Itf.int(value))
          case _               => None
      },
      front = Itf.int(Itf.field(ring, "front")),
      rear = Itf.int(Itf.field(ring, "rear")),
      size = Itf.int(Itf.field(ring, "size"))
    )

  private def scalaRing(queue: Queue[Integer]): Ring =
    Ring(
      slots = PrivateField
        .read[Array[Integer]](queue, "queue")
        .toList
        .map(slot => Option(slot).map(_.intValue)),
      front = PrivateField.read[Int](queue, "front"),
      rear = PrivateField.read[Int](queue, "rear"),
      size = PrivateField.read[Int](queue, "size")
    )

  private val traces = Itf.loadAll("/quint-traces/queue")

  test("the Quint traces exist") {
    assert(traces.nonEmpty)
  }

  traces.foreach { (file, states) =>
    test(s"Queue follows the Quint trace $file") {
      val initial = specRing(states.head)
      val queue = Queue[Integer](initial.slots.length)
      assertEquals(scalaRing(queue), initial, "state 0")

      states.zipWithIndex.drop(1).foreach { (state, index) =>
        val clue = s"state $index, after ${state.action}"
        state.action match
          case "enqueue" =>
            val a = Integer.valueOf(Itf.int(state.pick("a")))
            assert(queue.enqueue(a).isRight, clue)
          case "dequeue" =>
            val dequeued = Itf.list(state.variable("dequeued")).map(Itf.int)
            assertEquals(
              queue.dequeue().map(_.intValue),
              dequeued.lastOption,
              clue
            )
          case _ => fail(s"$clue: unknown action")

        val expected = specRing(state)
        assertEquals(scalaRing(queue), expected, clue)
        assertEquals(queue.empty, expected.size == 0, clue)
        assertEquals(queue.full, expected.size == expected.slots.length, clue)
      }
    }
  }
