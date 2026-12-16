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
import uk.gov.hmrc.rdsdatacacheproxy.euvat.actions.AgentAuthAction
import uk.gov.hmrc.rdsdatacacheproxy.euvat.services.AgentClientListService

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

class AgentClientListController @Inject() (
  authorise: AgentAuthAction,
  service: AgentClientListService,
  cc: ControllerComponents
)(implicit ec: ExecutionContext)
    extends BackendController(cc)
    with Logging {

  def getAllClients(start: Int, count: Int): Action[AnyContent] = authorise.async { implicit request =>
    if (start < 0 || count <= 0) {
      Future.successful(BadRequest(Json.obj("error" -> "start must be non-negative and count must be positive")))
    } else {
      service
        .getAllClients(request.credentialId, start, count)
        .map(clients => Ok(Json.toJson(clients)))
        .recover { case NonFatal(ex) =>
          logger.error("Error retrieving EU VAT agent clients", ex)
          InternalServerError(Json.obj("error" -> "Failed to retrieve agent clients"))
        }
    }
  }
}
