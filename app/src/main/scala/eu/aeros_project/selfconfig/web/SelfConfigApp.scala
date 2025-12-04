package eu.aeros_project.selfconfig.web

import org.apache.pekko.actor.{typed, ActorSystem}
import org.apache.pekko.actor.typed.scaladsl.adapter.*
import org.apache.pekko.util.Timeout
import cats.effect.*
import cats.effect.unsafe.implicits.global
import cats.implicits.*
import com.comcast.ip4s.*
import eu.aeros_project.selfconfig.resourcelistener.KafkaSelfConfigMessageProvider
import eu.aeros_project.selfconfig.webhandling.SelfConfigSystem
import org.http4s.HttpRoutes
import org.http4s.ember.server.*
import org.http4s.implicits.*
import org.http4s.server.Router

import scala.concurrent.duration.*
import scala.util.Properties

object SelfConfigApp extends IOApp {

  private val actorSystem          = ActorSystem("self-config-actor-system").toTyped
  private val kafkaServer          = Properties.envOrElse("KAFKA_SERVER", "localhost:29092")
  private val requirementsMetTopic = Properties.envOrElse("REQUIREMENTS_MET_TOPIC", "requirement-met-topic")
  private val requirementsMetGroup = Properties.envOrElse("REQUIREMENTS_MET_GROUP", "requirements-met-group")
  private val resourcesTopic       = Properties.envOrElse("RESOURCES_TOPIC", "resources-topic")
  private val timeout              = Timeout(5.seconds)

  private val selfConfigSystem = new SelfConfigSystem(
    SelfConfigSystem.SelfConfigSystemDependencies(actorSystem),
    SelfConfigSystem.SelfConfigSystemConfiguration(kafkaServer, requirementsMetTopic, timeout)
  ).initialize()

  private val resourceListener = new KafkaSelfConfigMessageProvider(
    KafkaSelfConfigMessageProvider.ResourceListenerDependencies(actorSystem, selfConfigSystem.selfConfigActor),
    KafkaSelfConfigMessageProvider.ResourceListenerConfig(resourcesTopic, kafkaServer, requirementsMetGroup, timeout)
  )
  resourceListener.buildStream().unsafeRunAndForget()

  private val services = new ReactionRoutes(selfConfigSystem).routes <+> new RequirementsRoutes(selfConfigSystem).routes

  private val httpApp = Router("/" -> services).orNotFound

  def run(args: List[String]): IO[ExitCode] = {
    EmberServerBuilder
      .default[IO]
      .withHost(ipv4"0.0.0.0")
      .withPort(port"8080")
      .withHttpApp(httpApp)
      .build
      .use(_ => IO.never)
      .as(ExitCode.Success)
  }

}
