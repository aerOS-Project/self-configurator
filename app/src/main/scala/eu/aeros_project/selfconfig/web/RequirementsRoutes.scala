package eu.aeros_project.selfconfig.web

import cats.effect.IO
import eu.aeros_project.selfconfig.algebras.RequirementsModelOps
import eu.aeros_project.selfconfig.configuration.model.RequirementsModel
import eu.aeros_project.selfconfig.model.ConfigElementId
import eu.aeros_project.selfconfig.model.validation.ValidationResult
import eu.aeros_project.selfconfig.serialization.json.SelfConfigSerialization.RequirementsModelProtocol
import io.circe.syntax.*
import org.http4s.*
import org.http4s.circe.*
import org.http4s.circe.CirceEntityDecoder.circeEntityDecoder
import org.http4s.dsl.io.*

class RequirementsRoutes(system: RequirementsModelOps[IO, String])
    extends RouteProvider[IO]
    with RequirementsModelProtocol {

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {
    case req @ POST -> Root / "requirements-model" =>
      for {
        model <- req.as[RequirementsModel]
        _ = system.addRequirementsModel(model)
        response <- Ok("Added Requirements Model".asJson)
      } yield response
    case DELETE -> Root / "requirements-model" / id =>
      for {
        requirementModelId <- IO.fromEither(ValidationResult.toThrowableEither(ConfigElementId(id)))
        _ = system.removeRequirementsModel(requirementModelId)
        response <- Ok(s"Removed Reaction Model With Id $id".asJson)
      } yield response
    case req @ POST -> Root / "requirements" / "enable-auto" =>
      for {
        _        <- system.enableAutoconfiguration()
        response <- Ok("Enabled autoconfiguration".asJson)
      } yield response
    case req @ POST -> Root / "requirements" / "disable-auto" =>
      for {
        _        <- system.disableAutoconfiguration()
        response <- Ok("Disabled autoconfiguration".asJson)
      } yield response
  }

}
