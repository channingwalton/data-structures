import org.typelevel.scalacoptions.ScalacOptions

val scala3Version = "3.7.4"

lazy val root = project
  .in(file("."))
  .settings(
    name := "data structures",
    version := "0.1.0-SNAPSHOT",
    scalaVersion := scala3Version,
    libraryDependencies ++= Seq(
      "org.scalameta" %% "munit" % "1.2.1" % Test,
      compilerPlugin(
        "org.polyvariant" % "better-tostring" % "0.3.17" cross CrossVersion.full
      )
    ),
    scalafmtOnCompile := true,
    scalafixOnCompile := true,
    semanticdbEnabled := true,
    semanticdbVersion := scalafixSemanticdb.revision,
    tpolecatScalacOptions ++= Set(
      ScalacOptions.other("-java-output-version:21")
    )
  )

addCommandAlias("commitCheck", "clean;test;scalafmtSbt;scalafmtAll;scalafixAll")
