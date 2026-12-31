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

package uk.gov.hmrc.rdsdatacacheproxy.euvat.controllers

import play.api.Logging
import play.api.libs.json.Json
import play.api.mvc.{Action, AnyContent, ControllerComponents}
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import uk.gov.hmrc.rdsdatacacheproxy.euvat.actions.EuVatAuthAction
import uk.gov.hmrc.rdsdatacacheproxy.euvat.services.EuVatService

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class EuVatController @Inject() (authorise: EuVatAuthAction, euVatService: EuVatService, cc: ControllerComponents)(implicit ec: ExecutionContext)
    extends BackendController(cc)
    with Logging {

  def searchClients(
    name: Option[String],
    vrn: Option[String],
    agentRef: Option[String],
    start: Int,
    count: Int,
    sort: Int,
    order: String
  ): Action[AnyContent] = authorise.async { implicit request =>
    val criteria = List(name, vrn, agentRef).flatten
    val validSort = sort >= 0 && sort <= 2
    val validOrder = Set("ASC", "DESC").contains(order)

    if (!Set("AgentRefNo", "VATAgentRefNo").contains(request.identifierName)) {
      Future.successful(Forbidden(Json.obj("error" -> "Agent access required")))
    } else if (criteria.size != 1 || criteria.headOption.exists(_.trim.isEmpty)) {
      Future.successful(BadRequest(Json.obj("error" -> "Provide exactly one non-empty search criterion")))
    } else if (start < 0 || count <= 0 || !validSort || !validOrder) {
      Future.successful(BadRequest(Json.obj("error" -> "Invalid pagination or sort parameters")))
    } else {
      euVatService
        .searchClients(request.credId, name, vrn, agentRef, start, count, sort, order)
        .map(response => Ok(Json.toJson(response)))
        .recover { case ex: Exception =>
          logger.error("Error while searching EU VAT clients", ex)
          InternalServerError(Json.obj("error" -> "Failed to search EU VAT clients"))
        }
    }
  }

  def retrieveTraderByVrn: Action[AnyContent] =
    authorise.async:
      implicit request =>
        val vrn = request.identifierValue
        euVatService
          .retrieveTraderByVrn(vrn)
          .map {
            case Some(trader) =>
              logger.info(s"Trader found for VRN: $vrn")
              Ok(Json.toJson(trader))
            case None =>
              logger.warn(s"No trader known facts found for VRN: $vrn")
              NotFound(Json.obj("message" -> s"No trader found for VRN $vrn"))
          }
          .recover { case ex: Exception =>
            logger.error("Error while retrieving traders known facts from oracle database", ex)
            InternalServerError("Failed to retrieve traders known facts")
          }

  def getClientListDownloadStatus(
    credentialId: String,
    serviceName: String,
    gracePeriod: Int
  ): Action[AnyContent] = authorise.async { implicit request =>

    if (credentialId.trim.isEmpty || serviceName.trim.isEmpty) {
      Future.successful(
        BadRequest(
          Json.obj("error" -> "credentialId and serviceName must be provided")
        )
      )
    } else {
      euVatService
        .getClientListDownloadStatus(
          credentialId,
          serviceName,
          gracePeriod
        )
        .map { status =>
          logger.info(
            s"Client list download status for service: $serviceName is $status"
          )

          Ok(Json.obj("status" -> status.toString))
        }
        .recover { case ex: Exception =>
          logger.error(
            "Error while retrieving client list download status from oracle database",
            ex
          )

          InternalServerError(
            Json.obj("error" -> "Failed to retrieve client list download status")
          )
        }
    }
  }

}
