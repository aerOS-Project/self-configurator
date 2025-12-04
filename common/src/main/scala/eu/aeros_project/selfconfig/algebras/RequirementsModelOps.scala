package eu.aeros_project.selfconfig.algebras

import eu.aeros_project.selfconfig.configuration.model.RequirementsModel
import eu.aeros_project.selfconfig.model.ConfigElementId

trait RequirementsModelOps[F[_], Result] {

  def addRequirementsModel(requirementModel: RequirementsModel): F[Result]

  def removeRequirementsModel(id: ConfigElementId): F[Result]

  def enableAutoconfiguration(): F[Result]

  def disableAutoconfiguration(): F[Result]

}
