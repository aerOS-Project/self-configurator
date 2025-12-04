Global / onChangedBuildSource := ReloadOnSourceChanges

Global / scalacOptions ++= Seq(
  "-deprecation",         // Emit warning and location for usages of deprecated APIs.
  "-explain",             // Explain errors in more detail.
  "-feature",             // Emit warning and location for usages of features that should be imported explicitly.
  "-print-lines",         // Show source code line numbers.
  "-unchecked",           // Enable additional warnings where generated code depends on assumptions
  "-Xfatal-warnings",     // Fail the compilation if there are any warnings.
  "-Xmigration",          // Warn about constructs whose behavior may have changed since version.
  "-source:3.0",
  "-encoding", "utf8"
)

import sbt.Keys.libraryDependencies

name         := "self-configurator"
organization := "eu.aeros-project"

val Version = new {
  val cats                     = "2.13.0"
  val catsEffectScalaTest      = "1.7.0"
  val circe                    = "0.14.15"
  val fs2Kafka                 = "3.9.1" // "3.7.0"
  val http4s                   = "0.23.33"
  val leveldbjni               = "1.8"
  val logbackClassic           = "1.5.21"
  val pekko                    = "1.3.0"
  val postgresql               = "42.7.8"
  val scala3                   = "3.3.7" // LTS
  val scalactic                = "3.2.19"
  val scalaLogging             = "3.9.6"
  val scalaParallelCollections = "1.2.0"
  val scalaTest                = "3.2.19"
  val slf4j                    = "2.0.17"
}

lazy val automatedConfigurationRoot = project
  .in(file("."))
  .settings(
    version := "1.0.7",
    commonSettings
  )
  .aggregate(common, resourceListener, registry, smart, app, `web-handling`)

lazy val common = project
  .in(file("common"))
  .settings(
    name := "common",
    commonSettings,
    libraryDependencies += "org.typelevel"              %% "cats-core"     % Version.cats,
    libraryDependencies += "io.circe"                   %% "circe-core"    % Version.circe,
    libraryDependencies += "io.circe"                   %% "circe-generic" % Version.circe,
    libraryDependencies += "io.circe"                   %% "circe-parser"  % Version.circe,
    libraryDependencies += "com.typesafe.scala-logging" %% "scala-logging" % Version.scalaLogging,
    libraryDependencies ++= testDependencies
  )

lazy val resourceListener = project
  .settings(
    name := "resource-listener",
    commonSettings
  )
  .dependsOn(common, smart)

lazy val registry = project
  .settings(
    name := "registry",
    commonSettings
  )
  .dependsOn(common)

lazy val smart = project
  .settings(
    name := "smart",
    commonSettings,
    libraryDependencies ++= pekkoDependencies,
    libraryDependencies ++= testDependencies,
    libraryDependencies ++= Seq(
      "ch.qos.logback"              % "logback-classic"             % Version.logbackClassic,
      "com.github.fd4s"            %% "fs2-kafka"                   % Version.fs2Kafka,
      "com.typesafe.scala-logging" %% "scala-logging"               % Version.scalaLogging,
      "org.apache.pekko"           %% "pekko-persistence-query"     % Version.pekko,
      "org.apache.pekko"           %% "pekko-persistence-testkit"   % Version.pekko % Test,
      "org.apache.pekko"           %% "pekko-persistence-typed"     % Version.pekko,
      "org.apache.pekko"           %% "pekko-serialization-jackson" % Version.pekko,
      "org.fusesource.leveldbjni"   % "leveldbjni-all"              % Version.leveldbjni,
      "org.postgresql"              % "postgresql"                  % Version.postgresql,
      "org.scalactic"              %% "scalactic"                   % Version.scalactic,
      "org.slf4j"                   % "slf4j-api"                   % Version.slf4j,
      "org.slf4j"                   % "slf4j-simple"                % Version.slf4j
    )
  )
  .dependsOn(common)

lazy val app = project
  .dependsOn(smart, common, `web-handling`, resourceListener)
  .settings(
    name := "app",
    commonSettings,
    libraryDependencies += "org.http4s"    %% "http4s-dsl"                    % Version.http4s,
    libraryDependencies += "org.http4s"    %% "http4s-ember-client"           % Version.http4s,
    libraryDependencies += "org.http4s"    %% "http4s-ember-server"           % Version.http4s,
    libraryDependencies += "org.http4s"    %% "http4s-circe"                  % Version.http4s,
    libraryDependencies += "io.circe"      %% "circe-literal"                 % Version.circe,
    libraryDependencies += "org.scalatest" %% "scalatest"                     % Version.scalaTest           % Test,
    libraryDependencies += "org.typelevel" %% "cats-effect-testing-scalatest" % Version.catsEffectScalaTest % Test,
    assemblySettings
  )

lazy val `web-handling` = project
  .dependsOn(smart, common)
  .settings(
    name := "web-handling",
    commonSettings
  )

lazy val commonSettings = Seq(
  // To make the default compiler and REPL use Dotty
  scalaVersion := Version.scala3
)

lazy val pekkoDependencies = Seq(
  "org.apache.pekko" %% "pekko-cluster-typed"       % Version.pekko,
  "org.apache.pekko" %% "pekko-actor-testkit-typed" % Version.pekko % Test
)

val testDependencies = Seq(
  "org.scalatest"          %% "scalatest"                  % Version.scalaTest,
  "org.scala-lang.modules" %% "scala-parallel-collections" % Version.scalaParallelCollections
).map(_ % Test)

lazy val assemblySettings = sbtassembly.AssemblyPlugin.assemblySettings ++ Seq(
  assembly / assemblyMergeStrategy := {
    case PathList("module-info.class")                                 => MergeStrategy.discard
    case PathList("META-INF", "versions", xs @ _, "module-info.class") => MergeStrategy.discard
    // case PathList("ch.qos.logback", "module-info.class") => MergeStrategy.first
    // case x if x.endsWith("module-info.class")  => MergeStrategy.first
    // case PathList("version.conf") => MergeStrategy.concat
    // case PathList("reference.conf") => MergeStrategy.concat
    // case PathList("logback-test.xml") => MergeStrategy.discard
    // case PathList("org", "apache", "commons", "logging", _*) => MergeStrategy.first
    // case PathList("org", "scala-lang", "modules", "scala-xml", _*) => MergeStrategy.first
    // case PathList("org", "apache", "commons", "codec", _*) => MergeStrategy.first
    // case PathList("org", "apache", "http", _*) => MergeStrategy.first
    // case PathList("mozilla", "public-suffix-list.txt") => MergeStrategy.first
    // case PathList("io", "getquill", _*) => MergeStrategy.first
    // case PathList("javax", "xml", _*) => MergeStrategy.first
    // case PathList("application.conf") => MergeStrategy.discard
    // The above would be an error, since rename below is executed before any other MergeStrategy
    // case PathList("application-docker.conf") =>
    //   CustomMergeStrategy.rename(_ => "application.conf")
    // case x if x.endsWith("module-info.class") => MergeStrategy.discard
    // case x if x.endsWith("struct.proto") => MergeStrategy.last
    // case x if x.endsWith("descriptor.proto") => MergeStrategy.last
    // case x if x.endsWith("any.proto") => MergeStrategy.last
    // case x if x.endsWith("empty.proto") => MergeStrategy.last
    // case x if x.endsWith("version.conf") => MergeStrategy.last
    case x => MergeStrategy.defaultMergeStrategy(x)
  },
  assembly / assemblyJarName := "self-configurator-assembly.jar",
  assembly / mainClass := Some("eu.aeros_project.selfconfig.web.SelfConfigApp"),
  assembly / test := {}
)
