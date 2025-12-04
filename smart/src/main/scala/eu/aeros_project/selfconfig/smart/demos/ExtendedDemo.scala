package eu.aeros_project.selfconfig.smart.demos

import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.actor.typed.ActorRef
import org.apache.pekko.actor.typed.scaladsl.adapter.*
import cats.effect.unsafe.implicits.global
import eu.aeros_project.selfconfig.smart.behavior.*
import eu.aeros_project.selfconfig.smart.behavior.DefaultReactionHandler.DefaultReactionHandlerConfig
import eu.aeros_project.selfconfig.smart.behavior.KafkaSendingNotifier.RequirementsMetKafkaConfig
import eu.aeros_project.selfconfig.smart.behavior.ReactionHandler.ReactionHandlerMessage
import eu.aeros_project.selfconfig.smart.behavior.RequirementsMetNotifier.RequirementsMetMessage
import eu.aeros_project.selfconfig.smart.behavior.model.systemconfig.SystemConfigCommand.{
  AddFunctionalityModel,
  AddReactionModel,
  AddResource,
  RemoveResource
}
import eu.aeros_project.selfconfig.smart.behavior.model.systemconfig.SystemConfigResponse

import scala.io.StdIn.readLine

object ExtendedDemo extends App {

  import eu.aeros_project.selfconfig.smart.demos.DemoBehaviours.*
  import eu.aeros_project.selfconfig.smart.demos.DemoObjects.*

  val actorSystem          = ActorSystem("self-config-actor-system").toTyped
  val kafkaServer          = "localhost:29092"
  val requirementsMetTopic = "requirement-met-topic"
  val requirementsMetActor: ActorRef[RequirementsMetMessage] =
    actorSystem.systemActorOf(
      KafkaSendingNotifier(RequirementsMetKafkaConfig(requirementsMetTopic, kafkaServer)),
      "requirements-met-kafka"
    )
  val reactorActor =
    actorSystem.systemActorOf(DefaultReactionHandler.apply(DefaultReactionHandlerConfig(kafkaServer)), "reactor-kafka")
  val responseProbe = actorSystem.systemActorOf(ResponseProbeBehavior, "response-probe")
  val selfConfigActor =
    actorSystem.systemActorOf(SystemConfigBehavior(requirementsMetActor, reactorActor), "self-config-behavior")
  val kafkaListener1: Unit =
    TestKafkaConsumer.apply(kafkaServer, "requirements-met-listener", requirementsMetTopic).unsafeRunAndForget()
  val kafkaListener2: Unit =
    TestKafkaConsumer.apply(kafkaServer, "reaction-listener", requirementsMetTopic).unsafeRunAndForget()

  println(Console.BLUE + "[Step 1/Start] Defining Requirements ... ")
  readLine()

  selfConfigActor ! AddFunctionalityModel(SecurityFunctionality, responseProbe)
  selfConfigActor ! AddFunctionalityModel(ThermostatFunctionality, responseProbe)
  selfConfigActor ! AddFunctionalityModel(SmartHomeFunctionality, responseProbe)

  println(Console.BLUE + "[Step 1/End] Defined Requirements ")
  readLine()

  println(Console.BLUE + "[Step 2/Start] Set reaction model ...")
  readLine()

  selfConfigActor ! AddReactionModel(WideViewCamReactionModel, responseProbe)

  readLine()
  println(Console.BLUE + "[Step 2/End] Set reaction model")
  println(Console.BLUE + "[Step 3/Start] Add security_functionality resources...")
  readLine()

  selfConfigActor ! AddResource(WideViewCamera, responseProbe)
  selfConfigActor ! AddResource(FrontCamera, responseProbe)
  selfConfigActor ! AddResource(BackCamera, responseProbe)

  readLine()
  println(Console.BLUE + "[Step 3/End] Added security_functionality resources")

  println(Console.BLUE + "[Step 4/Start] Add rest of the resources...")
  readLine()

  selfConfigActor ! AddResource(SmartHomeManagerResource, responseProbe)
  selfConfigActor ! AddResource(ThermometerResource, responseProbe)
  selfConfigActor ! AddResource(AcResource, responseProbe)

  readLine()
  println(Console.BLUE + "[Step 4/End] Added rest of the resources")
  readLine()

  println(Console.BLUE + "[Step 5/Start] Reaction to ac going down")

  selfConfigActor ! AddReactionModel(AcGoesDownReactionModel, responseProbe)
  readLine()

  println(Console.BLUE + "[Step 5/End] Reaction to ac going down")
  readLine()

  println(Console.BLUE + "[Step 6/Start] Remove AC")
  readLine()

  selfConfigActor ! RemoveResource(AcResource, responseProbe)
  readLine()

  println(Console.BLUE + "[Step 6/End] Remove AC")

}
