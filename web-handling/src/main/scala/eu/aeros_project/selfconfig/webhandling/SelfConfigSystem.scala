package eu.aeros_project.selfconfig.webhandling

import org.apache.pekko.actor.typed
import org.apache.pekko.actor.typed.ActorRef
import org.apache.pekko.util.Timeout
import cats.effect.*
import eu.aeros_project.selfconfig.algebras.{ReactionModelOps, RequirementsModelOps}
import eu.aeros_project.selfconfig.configuration.model.{ReactionId, ReactionModel, RequirementsModel}
import eu.aeros_project.selfconfig.model.ConfigElementId
import eu.aeros_project.selfconfig.smart.behavior.DefaultReactionHandler.DefaultReactionHandlerConfig
import eu.aeros_project.selfconfig.smart.behavior.KafkaSendingNotifier.RequirementsMetKafkaConfig
import eu.aeros_project.selfconfig.smart.behavior.RequirementsMetNotifier.RequirementsMetMessage
import eu.aeros_project.selfconfig.smart.behavior.model.systemconfig.SystemConfigCommand.*
import eu.aeros_project.selfconfig.smart.behavior.model.systemconfig.{SystemConfigCommand, SystemConfigResponse}
import eu.aeros_project.selfconfig.smart.behavior.{
  DefaultReactionHandler,
  KafkaSendingNotifier,
  ReactionHandler,
  SystemConfigBehavior
}
import eu.aeros_project.selfconfig.webhandling.SelfConfigSystem.*

class SelfConfigSystem(dependencies: SelfConfigSystemDependencies, config: SelfConfigSystemConfiguration) {
  private val typedSystem: typed.ActorSystem[Nothing] = dependencies.system

  def initialize(): InitializedSelfConfigSystem = {
    val requirementsMetActor: ActorRef[RequirementsMetMessage] =
      typedSystem.systemActorOf(
        KafkaSendingNotifier(RequirementsMetKafkaConfig(config.requirementsMetTopicName, config.kafkaBoostrapServer)),
        "requirements-met-kafka"
      )
    val reactorActor: ActorRef[ReactionHandler.ReactionHandlerMessage] = typedSystem.systemActorOf(
      DefaultReactionHandler.apply(DefaultReactionHandlerConfig(config.kafkaBoostrapServer)),
      "reactor-kafka"
    )
    val selfConfigActor: ActorRef[SystemConfigCommand] =
      typedSystem.systemActorOf(SystemConfigBehavior(requirementsMetActor, reactorActor), "self-config-behavior")

    new InitializedSelfConfigSystem(selfConfigActor)(config.timeout, typedSystem)
  }
}

class InitializedSelfConfigSystem(
  val selfConfigActor: ActorRef[SystemConfigCommand]
)(implicit val timeout: Timeout, typedSystem: typed.ActorSystem[Nothing])
    extends ReactionModelOps[IO, String]
    with RequirementsModelOps[IO, String] {

  import org.apache.pekko.actor.typed.scaladsl.AskPattern.Askable
  import org.apache.pekko.actor.typed.scaladsl.AskPattern.schedulerFromActorSystem

  override def addReactionModel(reactionModel: ReactionModel): IO[String] = {
    IO.fromFuture(IO.pure(selfConfigActor.ask(ref => AddReactionModel(reactionModel, ref))))
      .map { case response: SystemConfigResponse => mapSystemConfigResponseToString(response) }
  }

  override def removeReactionModel(id: ReactionId): IO[String] = {
    IO.fromFuture(IO.pure(selfConfigActor.ask(ref => RemoveReactionModel(id, ref))))
      .map { case response: SystemConfigResponse => mapSystemConfigResponseToString(response) }
  }

  override def addRequirementsModel(requirementsModel: RequirementsModel): IO[String] = {
    IO.fromFuture(IO.pure(selfConfigActor.ask(ref => AddFunctionalityModel(requirementsModel, ref))))
      .map { case response: SystemConfigResponse => mapSystemConfigResponseToString(response) }
  }

  override def removeRequirementsModel(id: ConfigElementId): IO[String] = {
    IO.fromFuture(IO.pure(selfConfigActor.ask(ref => RemoveFunctionalityModel(id, ref))))
      .map { case response: SystemConfigResponse => mapSystemConfigResponseToString(response) }
  }

  override def enableAutoconfiguration(): IO[String] = IO
    .fromFuture(IO.pure(selfConfigActor.ask(ref => EnableAutoConfiguration(ref))))
    .map { case response: SystemConfigResponse => mapSystemConfigResponseToString(response) }

  override def disableAutoconfiguration(): IO[String] = IO
    .fromFuture(IO.pure(selfConfigActor.ask(ref => DisableAutoConfiguration(ref))))
    .map { case response: SystemConfigResponse => mapSystemConfigResponseToString(response) }

  private def mapSystemConfigResponseToString(response: SystemConfigResponse): String = response match {
    case SystemConfigResponse.SystemConfigAck(command)              => s"Successfully executed $command "
    case SystemConfigResponse.SystemConfigFailure(command, message) => s"Failed executing $command with $message"
  }
}

object SelfConfigSystem {
  case class SelfConfigSystemDependencies(system: typed.ActorSystem[Nothing])

  case class SelfConfigSystemConfiguration(
    kafkaBoostrapServer: String,
    requirementsMetTopicName: String,
    timeout: Timeout
  )
}
