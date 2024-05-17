import org.typelevel.scalacoptions.ScalacOptions

val scala3Version = "3.4.1"

lazy val root = project
  .in(file("."))
  .settings(
    name := "data structures",
    version := "0.1.0-SNAPSHOT",
    scalaVersion := scala3Version,
    libraryDependencies += "org.scalameta" %% "munit" % "0.7.29" % Test,
    scalafmtOnCompile := true,
    scalafixOnCompile := true,
    semanticdbEnabled := true,
    semanticdbVersion := scalafixSemanticdb.revision,
    tpolecatScalacOptions ++= Set(
      ScalacOptions.other("-java-output-version:21"),
      ScalacOptions.other("-source:future")
    )
  )
