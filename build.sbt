import scala.sys.process.{Process, ProcessLogger}

val scala3Version = "3.8.1"

lazy val quintCheck = taskKey[Unit](
  "Typecheck, test and simulate the Quint specs (quint/check.sh). Needs quint."
)
lazy val quintTraces = taskKey[Seq[File]](
  "Generate the Quint traces that the *TraceSuite tests replay. Needs quint and jq."
)
lazy val quintTraceTest = taskKey[Unit](
  "Generate the Quint traces, then run the *TraceSuite tests against them."
)

/** Runs a script from the project folder, logs its output, and fails the task
  * if the script fails.
  */
def runScript(base: File, script: String, log: Logger): Unit = {
  val exitCode =
    Process(Seq(script), base).!(ProcessLogger(log.info(_), log.error(_)))
  if (exitCode != 0) sys.error(s"$script failed with exit code $exitCode")
}

val scala3ScalacOptions = Seq(
  "-encoding",
  "utf8",
  "-deprecation",
  "-feature",
  "-unchecked",
  "-language:experimental.macros",
  "-language:higherKinds",
  "-language:implicitConversions",
  "-Xkind-projector",
  "-Wvalue-discard",
  "-Wnonunit-statement",
  "-Wunused:implicits",
  "-Wunused:explicits",
  "-Wunused:imports",
  "-Wunused:locals",
  "-Wunused:params",
  "-Wunused:privates",
  "-java-output-version:21"
)

lazy val root = project
  .in(file("."))
  .settings(
    name := "data structures",
    version := "0.1.0-SNAPSHOT",
    scalaVersion := scala3Version,
    libraryDependencies ++= Seq(
      "org.scalameta" %% "munit" % "1.2.2" % Test,
      "io.circe" %% "circe-parser" % "0.14.17" % Test,
      compilerPlugin(
        "org.polyvariant" % "better-tostring" % "0.3.17" cross CrossVersion.full
      )
    ),
    scalafmtOnCompile := true,
    scalafixOnCompile := true,
    semanticdbEnabled := true,
    semanticdbVersion := scalafixSemanticdb.revision,
    scalacOptions ++= scala3ScalacOptions,
    // These tasks run scripts that sbt cannot see into, so they must run on
    // every call: sbt must not cache them.
    quintCheck := Def.uncached {
      runScript(baseDirectory.value, "quint/check.sh", streams.value.log)
    },
    quintTraces := Def.uncached {
      val base = baseDirectory.value
      runScript(base, "quint/generate-traces.sh", streams.value.log)
      (base / "src" / "test" / "resources" / "quint-traces" ** "*.itf.json")
        .get()
    },
    quintTraceTest := Def.uncached {
      Def
        .sequential(quintTraces, (Test / testOnly).toTask(" *TraceSuite"))
        .value
    }
  )

addCommandAlias(
  "commitCheck",
  "clean;quintCheck;quintTraceTest;testFull;scalafmtSbt;scalafmtAll;scalafixAll"
)
