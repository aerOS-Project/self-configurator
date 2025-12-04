package eu.aeros_project.selfconfig.model.validation

import cats.implicits.*
import eu.aeros_project.selfconfig.model.*

object SelfConfigDomainValidators:
  def nonBlankString[T <: String](parameterName: String)(value: T): ValidationResult[T] =
    if (value.isBlank) StringParameterCannotBeEmpty(parameterName).invalidNel
    else value.validNel

  def positiveDouble[T <: Double](parameterName: String)(value: T): ValidationResult[T] =
    if (value <= 0) DoubleParameterHasToBePositive(parameterName).invalidNel
    else value.validNel
