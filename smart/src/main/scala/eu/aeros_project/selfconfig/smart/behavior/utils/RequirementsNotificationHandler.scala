package eu.aeros_project.selfconfig.smart.behavior.utils

import org.apache.pekko.actor.typed.ActorRef
import eu.aeros_project.selfconfig.configuration.model.*
import eu.aeros_project.selfconfig.model.Resource
import eu.aeros_project.selfconfig.smart.behavior.RequirementsMetNotifier.{
  RequirementsMet,
  RequirementsMetMessage,
  RequirementsNotMet
}
import eu.aeros_project.selfconfig.smart.behavior.SystemConfigBehavior.*
import eu.aeros_project.selfconfig.smart.behavior.model.systemconfig.SystemConfigState
import eu.aeros_project.selfconfig.smart.behavior.model.systemconfig.SystemConfigState.{WithRequirements, WithResources}

trait RequirementsNotificationHandler extends RequirementCheck:

  def requirementsNotification(
    requirementsMetNotifier: ActorRef[RequirementsMetMessage]
  ): SystemConfigState => Unit = {
    case state: WithRequirements =>
      val availableResources: Set[Resource] = state match {
        case wr: WithResources => wr.resources.toSortedSet
        case _                 => Set.empty
      }
      val allRequirements: Set[RequirementsModel] = state.requirements.toSortedSet
      val notifierMessage: RequirementsMetMessage = buildNotificationMessage(state, availableResources, allRequirements)
      requirementsMetNotifier ! notifierMessage
    case _ => ()
  }

  private def buildNotificationMessage(
    state: SystemConfigState,
    availableResources: Set[Resource],
    allRequirements: Set[RequirementsModel]
  ): RequirementsMetMessage =
    if (state.isAutoConfigurationEnabled && state.autoConfigState.activeRequirements.nonEmpty) {
      RequirementsMet(
        state.autoConfigState.activeRequirements,
        availableResources,
        allRequirements
      )
    } else if (!state.isAutoConfigurationEnabled && areRequirementsMet(allRequirements, availableResources)) {
      RequirementsMet(
        allRequirements,
        availableResources,
        allRequirements
      )
    } else {
      RequirementsNotMet(allRequirements, availableResources)
    }
