addSbtPlugin("org.scalameta" % "sbt-scalafmt" % "2.5.6")
addSbtPlugin(
  ("ch.epfl.scala" % "sbt-scalafix" % "0.14.5")
    .exclude("org.scala-lang.modules", "scala-collection-compat_3")
)
