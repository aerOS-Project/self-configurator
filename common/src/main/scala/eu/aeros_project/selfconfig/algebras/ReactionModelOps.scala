package eu.aeros_project.selfconfig.algebras

import eu.aeros_project.selfconfig.configuration.model.{ReactionId, ReactionModel}

trait ReactionModelOps[F[_], Result] {

  def addReactionModel(reactionModel: ReactionModel): F[Result]

  def removeReactionModel(id: ReactionId): F[Result]

}
