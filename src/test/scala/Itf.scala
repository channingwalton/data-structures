import io.circe.Json
import io.circe.parser.parse

import scala.io.Source

/** One state of a trace in the Informal Trace Format (ITF), as
  * `quint run --mbt --out-itf` writes it.
  */
final class ItfState(json: Json):

  /** The value of a spec variable, by its name without the module prefix. */
  def variable(name: String): Json =
    val obj = json.asObject.getOrElse(Itf.invalid("a state", json))
    obj.toList
      .collectFirst { case (key, value) if key.endsWith(s"::$name") => value }
      .getOrElse(Itf.invalid(s"the variable $name", json))

  /** The name of the action that made this state. */
  def action: String = Itf.string(Itf.field(json, "mbt::actionTaken"))

  /** The value that the action picked for the `nondet` binding `name`. */
  def pick(name: String): Json =
    Itf
      .option(Itf.field(Itf.field(json, "mbt::nondetPicks"), name))
      .getOrElse(Itf.invalid(s"a pick for $name", json))

/** Reads ITF traces and decodes ITF values. */
object Itf:

  /** The traces in a resource folder, named `trace_0.itf.json`,
    * `trace_1.itf.json` and so on, with the name of each file.
    */
  def loadAll(folder: String): List[(String, List[ItfState])] =
    LazyList
      .from(0)
      .map(i => s"trace_$i.itf.json")
      .map(file => load(s"$folder/$file").map(file -> _))
      .takeWhile(_.isDefined)
      .flatten
      .toList

  private def load(resource: String): Option[List[ItfState]] =
    Option(getClass.getResourceAsStream(resource)).map { stream =>
      val text =
        try Source.fromInputStream(stream, "UTF-8").mkString
        finally stream.close()
      val json = parse(text).fold(e => throw e, identity)
      list(field(json, "states")).map(ItfState(_))
    }

  /** `{"#bigint": "3"}` */
  def int(json: Json): Int = string(field(json, "#bigint")).toInt

  def string(json: Json): String =
    json.asString.getOrElse(invalid("a string", json))

  def list(json: Json): List[Json] =
    json.asArray.map(_.toList).getOrElse(invalid("a list", json))

  /** A record field. */
  def field(json: Json, name: String): Json =
    json.hcursor
      .downField(name)
      .focus
      .getOrElse(invalid(s"the field $name", json))

  /** A value of a sum type: `{"tag": "Full", "value": ...}`. */
  def variant(json: Json): (String, Json) =
    (string(field(json, "tag")), field(json, "value"))

  /** A value of the `Option` type that the specs define. */
  def option(json: Json): Option[Json] =
    variant(json) match
      case ("Some", value) => Some(value)
      case ("None", _)     => None
      case _               => invalid("Some or None", json)

  /** `{"#map": [[key, value], ...]}` */
  def map(json: Json): List[(Json, Json)] =
    list(field(json, "#map")).map { pair =>
      list(pair) match
        case List(key, value) => (key, value)
        case _                => invalid("a key and a value", pair)
    }

  def invalid(expected: String, json: Json): Nothing =
    throw IllegalArgumentException(
      s"Expected $expected in the ITF trace, found ${json.noSpaces.take(300)}"
    )
