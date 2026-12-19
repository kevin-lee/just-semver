import just.semver.SemVer
import SemVer.{Major, Minor}
import kevinlee.sbt.SbtCommon.crossVersionProps
import org.typelevel.scalacoptions.ScalacOptions

ThisBuild / scalaVersion := props.ProjectScalaVersion
ThisBuild / organization := "io.kevinlee"
ThisBuild / crossScalaVersions := props.CrossScalaVersions

ThisBuild / developers := List(
  Developer(
    "kevin-lee",
    "Kevin Lee",
    "kevin.code@kevinlee.io",
    url("https://github.com/kevin-lee")
  )
)
ThisBuild / homepage := url("https://github.com/kevin-lee/just-semver").some
ThisBuild / scmInfo :=
  ScmInfo(
    url("https://github.com/kevin-lee/just-semver"),
    "git@github.com:kevin-lee/just-semver.git"
  ).some
ThisBuild / licenses := props.licenses

lazy val checkRootNotPublished = taskKey[Unit](
  "Check that the root project is not published and depends on no module (https://github.com/kevin-lee/just-semver/issues/295)"
)

lazy val justSemVer = (project in file("."))
  .enablePlugins(DevOopsGitHubReleasePlugin)
  .settings(
    name := props.RepoName,
    description := "Semantic Versioning (SemVer) for Scala",
    /* The root project has no sources. Users depend on `just-semver-core` and `just-semver-decver`.
     * If the root project is published with module dependencies, it brings the Scala.js and Scala Native modules
     * to JVM users (https://github.com/kevin-lee/just-semver/issues/295).
     */
    publish / skip := true,
    checkRootNotPublished := {
      val projectId          = thisProject.value.id
      val isPublishSkipped   = (publish / skip).value
      val moduleDependencies = thisProject.value.dependencies.map(_.project.project)

      val problems = List(
        if (isPublishSkipped) None
        else Some(s"`$projectId / publish / skip` must be true, but it is false."),
        if (moduleDependencies.isEmpty) None
        else
          Some(s"`$projectId` must not depend on any module, but it depends on ${moduleDependencies.mkString(", ")}."),
      ).flatten

      problems match {
        case Nil =>
          streams.value.log.info(s"`$projectId` is not published and depends on no module.")
        case _ =>
          throw new MessageOnlyException(
            s"""The root project `$projectId` must not be published, and it must not depend on any module.
               |If it is published with module dependencies, JVM users get the Scala.js and Scala Native
               |standard libraries on their classpath (https://github.com/kevin-lee/just-semver/issues/295).
               |${problems.map(problem => s"- $problem").mkString("\n")}""".stripMargin
          )
      }
    },
  )
  .aggregate(
    coreJvm,
    coreJs,
    coreNative,
    decverJvm,
    decverJs,
    decverNative,
  )

import sbtcrossproject.CrossProject

lazy val core = module("core", crossProject(JVMPlatform, JSPlatform, NativePlatform))
  .settings(
    libraryDependencies ++= List(libs.tests.scalaCollectionCompat.value),
//    (Compile / compile) / scalacOptions ++= (if (isGhaPublishing) List.empty[String]
//                                           else ProjectInfo.commonWarts(scalaVersion.value)),
//    (Test / compile) / scalacOptions ++= (if (isGhaPublishing) List.empty[String]
//                                        else ProjectInfo.commonWarts(scalaVersion.value)),
//      (Compile / console / scalacOptions)
//        .value
//        .filterNot(option => option.contains("wartremover") || option.contains("import")),
//    Test / console / scalacOptions    :=
//      (Test / console / scalacOptions)
//        .value
//        .filterNot(option => option.contains("wartremover") || option.contains("import")),
// -----------

    /* WartRemover and scalacOptions { */
//      Compile / compile / wartremoverErrors ++= commonWarts((update / scalaBinaryVersion).value),
//      Test / compile / wartremoverErrors ++= commonWarts((update / scalaBinaryVersion).value),

    //      wartremoverErrors ++= Warts.all,
    /////////// wartremoverErrors ++= commonWarts((update / scalaBinaryVersion).value),
    //    Compile / console / wartremoverErrors   := List.empty,
//    Compile / console / wartremoverWarnings := List.empty,
//    Compile / console / scalacOptions       :=
//      (console / scalacOptions)
//        .value
//        .filterNot(option => option.contains("wartremover") || option.contains("import")),
//    Test / console / wartremoverErrors      := List.empty,
//    Test / console / wartremoverWarnings    := List.empty,
//    Test / console / scalacOptions          :=
//      (console / scalacOptions)
//        .value
//        .filterNot(option => option.contains("wartremover") || option.contains("import")),
//    /* } WartRemover and scalacOptions */
    console / initialCommands := """import just.semver.SemVer""",
  )

lazy val coreJvm = core.jvm
lazy val coreJs  = core.js.settings(jsSettings)

lazy val coreNative = core.native.settings(nativeSettings)

lazy val decver = module("decver", crossProject(JVMPlatform, JSPlatform, NativePlatform))
  .settings(
    libraryDependencies ++= List(libs.tests.scalaCollectionCompat.value),
  )
  .dependsOn(core % props.IncludeTest)

lazy val decverJvm = decver.jvm
lazy val decverJs  = decver.js.settings(jsSettings)

lazy val decverNative = decver.native.settings(nativeSettings)

lazy val props =
  new {
    val RepoName = "just-semver"

    val licenses = List("MIT" -> url("http://opensource.org/licenses/MIT"))

    val removeDottyIncompatible: ModuleID => Boolean =
      m =>
//        m.name == "wartremover" ||
        m.name == "ammonite" ||
          m.name == "kind-projector" ||
          m.name == "better-monadic-for" ||
          m.name == "mdoc"

    val isWartRemover: ModuleID => Boolean =
      m => m.name == "wartremover"

//    val ProjectScalaVersion: String      = "2.12.18"
//    val ProjectScalaVersion: String      = "3.1.3"
//    val ProjectScalaVersion: String      = "3.3.1"
    val ProjectScalaVersion: String      = "2.13.17"
    val CrossScalaVersions: List[String] =
      (
        if (isGhaPublishing) {
          // Publish version and the project version are the same so this logic is no longer required.
          //          (_: List[String]).diff(List(ProjectScalaVersion))
          identity[List[String]] _
        } else {
          identity[List[String]] _
        }
      ) (
        List(
          "2.12.21",
          "2.13.17",
          "3.3.5",
          ProjectScalaVersion
        ).distinct
      )

    val IncludeTest = "compile->compile;test->test"

    val HedgehogVersion = "0.15.0"

    val ScalaCollectionCompatVersion = "2.13.0"

  }

lazy val libs =
  new {

    lazy val tests = new {

      lazy val hedgehogLibs = Def.setting {
        val scalaV          = scalaVersion.value
        val hedgehogVersion = props.HedgehogVersion

        List(
          "qa.hedgehog" %%% "hedgehog-core"   % hedgehogVersion % Test,
          "qa.hedgehog" %%% "hedgehog-runner" % hedgehogVersion % Test,
          "qa.hedgehog" %%% "hedgehog-sbt"    % hedgehogVersion % Test
        )
      }

      lazy val scalaCollectionCompat =
        Def.setting("org.scala-lang.modules" %%% "scala-collection-compat" % props.ScalaCollectionCompatVersion % Test)
    }
  }

def isGhaPublishing: Boolean = sys.env.get("GHA_IS_PUBLISHING").fold(false)(_.toBoolean)

def isScala3(scalaVersion: String): Boolean = scalaVersion.startsWith("3.")

// scalafmt: off
def prefixedProjectName(name: String) = s"${props.RepoName}${if (name.isEmpty) "" else s"-$name"}"
// scalafmt: on

def module(projectName: String, crossProject: CrossProject.Builder): CrossProject = {
  val prefixedName = prefixedProjectName(projectName)
  crossProject
    .in(file(s"modules/$prefixedName"))
    .settings(
      name := prefixedName,
    )
    .settings(
      libraryDependencies ++= {
        if (isGhaPublishing) {
          List.empty[ModuleID]
        } else {
          SemVer.majorMinorPatch(SemVer.parseUnsafe(scalaVersion.value)) match {
            case (Major(2), Minor(11), _) =>
              List(compilerPlugin("org.wartremover" %% "wartremover" % "2.4.19" cross CrossVersion.full))
            case (_, _, _) =>
              List(compilerPlugin("org.wartremover" %% "wartremover" % "3.5.0" cross CrossVersion.full))
          }
        }
      },
      Compile / unmanagedSourceDirectories := {
        val sharedSourceDir = baseDirectory.value.getParentFile / "shared/src/main"
        val moreSrcs        =
          if (scalaVersion.value.startsWith("2.13") || scalaVersion.value.startsWith("2.12"))
            Seq(sharedSourceDir / "scala-2.12_2.13")
          else
            Seq.empty[File]
        ((Compile / unmanagedSourceDirectories).value ++ moreSrcs).distinct
      },
      //    useAggressiveScalacOptions := true,
      libraryDependencies := {
        lazy val hedgehogAll = libs.tests.hedgehogLibs.value
        crossVersionProps(Seq.empty[ModuleID], SemVer.parseUnsafe(scalaVersion.value)) {
          case (SemVer.Major(3), SemVer.Minor(0), _) =>
            hedgehogAll ++ libraryDependencies.value ++
              libraryDependencies.value.filterNot(m => m.organization == "org.wartremover" && m.name == "wartremover")

          case (Major(3), _, _) =>
            hedgehogAll ++ libraryDependencies.value

          case x =>
            hedgehogAll ++ libraryDependencies.value
        }
      },
      libraryDependencies := (
        if (isScala3(scalaVersion.value)) {
          libraryDependencies
            .value
            .filterNot(props.removeDottyIncompatible)
        } else {
          libraryDependencies.value
        }
      ),
      tpolecatScalacOptions += ScalacOptions.lintStrictUnsealedPatmat,
      scalacOptions ++= (if (isGhaPublishing) List.empty[String]
                         else ProjectInfo.commonWarts(scalaVersion.value)),
      Compile / console / scalacOptions :=
        (console / scalacOptions)
          .value
          .filterNot(option => option.contains("wartremover") || option.contains("import")),
      Compile / console / scalacOptions := {
        val wartOptions = ProjectInfo.commonWarts(scalaVersion.value)
        (console / scalacOptions)
          .value
          .filterNot(option => wartOptions.contains(option) || option.contains("-Wunused"))
      },
      Test / console / scalacOptions :=
        (console / scalacOptions)
          .value
          .filterNot(option => option.contains("wartremover") || option.contains("import")),
      Test / console / scalacOptions := {
        val wartOptions = ProjectInfo.commonWarts(scalaVersion.value)
        (console / scalacOptions)
          .value
          .filterNot(option => wartOptions.contains(option) || option.contains("-Wunused"))
      },
    )
}

lazy val jsSettings: SettingsDefinition = List(
  Test / fork := false,
  coverageEnabled := false
)

lazy val nativeSettings: SettingsDefinition = List(
  Test / fork := false,
  coverageEnabled := false
)
