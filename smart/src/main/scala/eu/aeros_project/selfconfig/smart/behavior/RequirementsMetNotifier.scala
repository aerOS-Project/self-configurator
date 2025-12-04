package eu.aeros_project.selfconfig.smart.behavior

import org.apache.pekko.actor.typed.Behavior
import org.apache.pekko.actor.typed.scaladsl.Behaviors
import eu.aeros_project.selfconfig.configuration.model.RequirementsModel
import eu.aeros_project.selfconfig.model.Resource
import eu.aeros_project.selfconfig.serialization.json.SelfConfigSerialization.RequirementsModelProtocol
import eu.aeros_project.selfconfig.smart.behavior.RequirementsMetNotifier.RequirementsMetMessage
import io.circe.Json
import io.circe.generic.auto.*
import io.circe.syntax.*

object RequirementsMetNotifier {
  sealed trait RequirementsMetMessage
  case class RequirementsMet(
    metRequirements: Set[RequirementsModel],
    resources: Set[Resource],
    allRequirements: Set[RequirementsModel]
  ) extends RequirementsMetMessage
  case class RequirementsNotMet(allRequirements: Set[RequirementsModel], resources: Set[Resource])
      extends RequirementsMetMessage
}

object KafkaSendingNotifier extends RequirementsModelProtocol {

  def apply(config: RequirementsMetKafkaConfig): Behavior[RequirementsMetMessage] = {
    val kafkaProducer = UnsafeKafkaProducer(config.bootstrapServer)
    Behaviors.receiveMessage[RequirementsMetMessage] {
      case rm: RequirementsMetNotifier.RequirementsMet =>
        kafkaProducer.sendMessageToKafka(
          config.topicName,
          rm.asJson.deepMerge(Json.obj("type" -> Json.fromString("RequirementsMet")))
        )
        Behaviors.same
      case rnm: RequirementsMetNotifier.RequirementsNotMet =>
        kafkaProducer.sendMessageToKafka(
          config.topicName,
          rnm.asJson.deepMerge(Json.obj("type" -> Json.fromString("RequirementsNotMet")))
        )
        Behaviors.same
    }
  }

  case class RequirementsMetKafkaConfig(
    topicName: String,
    bootstrapServer: String
  )
}
