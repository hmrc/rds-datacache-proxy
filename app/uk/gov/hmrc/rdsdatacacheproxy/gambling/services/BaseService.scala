/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.rdsdatacacheproxy.gambling.services

import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.Regime
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.errors.StatementError
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.errors.StatementError.{InvalidStatus, UnexpectedError}
import uk.gov.hmrc.rdsdatacacheproxy.shared.utils.GRNValidator

import scala.concurrent.{ExecutionContext, Future}

trait BaseService extends Logging {

  def withValidParams[T](
    regime: String,
    regNumber: String,
    baseText: String
  )(
    ifValid: (Regime, String) => Future[T]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regime=$regime regNumber=$regNumber"
    logger.info(s"[$baseText] $reqText")

    validateRegimeAndRegNumber(regime, regNumber) match
      case Left(error) =>
        logger.error(s"[$baseText] $error, $reqText")
        Future.successful(Left(error))
      case Right(validRegime) =>
        runAndRecover(baseText, reqText)(ifValid(validRegime, regNumber))

  def withValidParams[T](
    regime: String,
    regNumber: String,
    paginationStart: Int,
    paginationMaxRows: Int,
    baseText: String
  )(
    ifValid: (Regime, String, Int, Int) => Future[T]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regime=$regime regNumber=$regNumber pageNo=$paginationStart pageSize=$paginationMaxRows"
    logger.info(s"[$baseText] $reqText")

    validateRegimeAndRegNumber(regime, regNumber) match
      case Left(error) =>
        logger.error(s"[$baseText] $error, $reqText")
        Future.successful(Left(error))
      case Right(validRegime) =>
        runAndRecover(baseText, reqText)(ifValid(validRegime, regNumber, paginationStart, paginationMaxRows))

  def withValidParams[T](
    regime: String,
    regNumber: String,
    interestId: String,
    paginationStart: Int,
    paginationMaxRows: Int,
    baseText: String
  )(
    ifValid: (Regime, String, String, Int, Int) => Future[T]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regime=$regime regNumber=$regNumber interestId=$interestId pageNo=$paginationStart pageSize=$paginationMaxRows"
    logger.info(s"[$baseText] $reqText")

    validateRegimeAndRegNumber(regime, regNumber) match
      case Left(error) =>
        logger.error(s"[$baseText] $error, $reqText")
        Future.successful(Left(error))
      case Right(validRegime) =>
        runAndRecover(baseText, reqText)(ifValid(validRegime, regNumber, interestId, paginationStart, paginationMaxRows))

  def withValidParams[T](
    regime: Regime,
    regNumber: String,
    sortBy: Option[Int],
    orderBy: Option[String],
    baseText: String
  )(
    ifValid: (String, Int, String) => Future[T]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regNumber=$regNumber sortBy=$sortBy orderBy=$orderBy"
    logger.info(s"[$baseText] $reqText")

    validateRegimeAndRegNumber(regime.code, regNumber) match
      case Left(err) => Future.successful(Left(err))
      case Right(_) =>
        val sort = sortBy.filter(s => s == 1 || s == 2 || s == 3).getOrElse(3) // 1=PERIOD_START_DATE , 2=SUBMITTED_DATE , else PERIOD_END_DATE
        val order = orderBy.map(_.trim.toUpperCase()).filter(_ == "DESC").getOrElse("ASC")
        logger.info(s"[$baseText] $reqText sort=$sort order=$order")
        runAndRecover(baseText, reqText)(ifValid(regNumber, sort, order))

  def withValidParams[T](
    regime: String,
    regNumber: String,
    sortBy: Option[Int],
    orderBy: Option[String],
    baseText: String
  )(
    ifValid: (Regime, String, Int, String) => Future[T]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regime=$regime regNumber=$regNumber sortBy=$sortBy orderBy=$orderBy"
    logger.info(s"[$baseText] $reqText")

    validateRegimeAndRegNumber(regime, regNumber) match
      case Left(error) =>
        logger.error(s"[$baseText] $error, $reqText")
        Future.successful(Left(error))
      case Right(validRegime) =>
        // 1=period, 2=due date, 3=status, default to period
        val sort = sortBy.filter(s => s == 1 || s == 2 || s == 3).getOrElse(1)
        val order = orderBy.map(_.trim.toUpperCase()).filter(_ == "DESC").getOrElse("ASC")

        logger.info(s"[$baseText] $reqText sort=$sort order=$order")
        runAndRecover(baseText, reqText)(ifValid(validRegime, regNumber, sort, order))

  def withValidParams[T](
    regime: Regime,
    regNumber: String,
    consecNo: Int,
    baseText: String
  )(
    ifValid: (String, Int) => Future[T]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regNumber=$regNumber consecNo=$consecNo"
    logger.info(s"[$baseText] $reqText")

    validateRegimeAndRegNumber(regime.code, regNumber) match
      case Left(err) => Future.successful(Left(err))
      case Right(_)  => runAndRecover(baseText, reqText)(ifValid(regNumber, consecNo))

  def withValidBusinessSearchParams[T](
    regime: String,
    postCode: String,
    pageNo: Int,
    pageSize: Int,
    baseText: String
  )(
    ifValid: (Regime, String, Int, Int) => Future[T]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regime=$regime pageNo=$pageNo pageSize=$pageSize"
    logger.info(s"[$baseText] $reqText")

    validateRegimeAndPostCode(regime, postCode) match
      case Left(error) =>
        logger.error(s"[$baseText] $error, $reqText")
        Future.successful(Left(error))
      case Right(validRegime) =>
        runAndRecover(baseText, reqText)(ifValid(validRegime, postCode, pageNo, pageSize))

  def withValidStatusParams[T](
    regime: String,
    regNumber: String,
    consecNo: Int,
    status: Int,
    baseText: String
  )(
    ifValid: (Regime, String, Int, Int) => Future[T]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regime=$regime regNumber=$regNumber consecNo=$consecNo status=$status"
    logger.info(s"[$baseText] $reqText")

    val validated: Either[StatementError, Regime] =
      for
        validRegime <- validateRegimeAndRegNumber(regime, regNumber)
        _           <- Either.cond(status == 0 || status == 1, (), InvalidStatus)
      yield validRegime

    validated match
      case Left(error) =>
        logger.error(s"[$baseText] $error, $reqText")
        Future.successful(Left(error))
      case Right(validRegime) =>
        runAndRecover(baseText, reqText)(ifValid(validRegime, regNumber, consecNo, status))

  def withValidAgentParams[T](
    regime: String,
    credentialId: String,
    start: Int,
    count: Int,
    sort: Int,
    ascending: String,
    baseText: String
  )(
    ifValid: (Regime, String, Int, Int, Int, String) => Future[Either[StatementError, T]]
  )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regime=$regime credentialId=$credentialId start=$start"
    logger.info(s"$baseText $reqText")

    val validated: Either[StatementError, Regime] =
      for validRegime <- Regime.fromString(regime.trim)
      yield validRegime

    validated match
      case Left(error) =>
        logger.error(s"$baseText failed $error $reqText")
        Future.successful(Left(error))
      case Right(validRegime) =>
        runAndRecoverEither(baseText, reqText)(ifValid(validRegime, credentialId, start, count, sort, ascending))

  def withValidAgentParams[T](
    regime: String,
    credentialId: String,
    regNumber: String,
    baseText: String
  )(
    ifValid: (Regime, String, String) => Future[Either[StatementError, T]]
  )(using ec: ExecutionContext): Future[Either[StatementError, T]] =
    val reqText = s"regime=$regime credentialId=$credentialId regNumber=$regNumber"
    logger.info(s"$baseText $reqText")

    val validated: Either[StatementError, Regime] =
      for validRegime <- validateRegimeAndRegNumber(regime, regNumber)
      yield validRegime

    validated match
      case Left(error) =>
        logger.error(s"$baseText failed $error $reqText")
        Future.successful(Left(error))
      case Right(validRegime) =>
        runAndRecoverEither(baseText, reqText)(ifValid(validRegime, credentialId, regNumber))

  private def runAndRecover[T](baseText: String, reqText: String)(
    action: => Future[T]
  )(using ec: ExecutionContext): Future[Either[StatementError, T]] =
    action
      .map(result => Right(result))
      .recover { case ex: Exception =>
        logger.error(s"[$baseText] Unexpected error $reqText", ex)
        Left(UnexpectedError)
      }

  protected def runAndRecoverEither[T](baseText: String, reqText: String)(
    action: => Future[Either[StatementError, T]]
  )(using ec: ExecutionContext): Future[Either[StatementError, T]] =
    action
      .map(result => result)
      .recover { case ex: Exception =>
        logger.error(s"$baseText unexpected error $reqText", ex)
        Left(UnexpectedError)
      }

  private def validateRegimeAndRegNumber(regime: String, regNumber: String): Either[StatementError, Regime] =
    for
      validRegime <- Regime.fromString(regime.trim)
      _           <- GRNValidator.validateRegime(validRegime, regNumber)
      _           <- GRNValidator.validateRegNum(validRegime, regNumber)
    yield validRegime

  private def validateRegimeAndPostCode(regime: String, postCode: String): Either[StatementError, Regime] =
    for
      validRegime <- Regime.fromString(regime.trim)
      _           <- Either.cond(validRegime == Regime.MGD, (), StatementError.InvalidRegimeCode)
      _           <- Either.cond(postCode.trim.nonEmpty, (), StatementError.InvalidPostCode)
    yield validRegime
}
