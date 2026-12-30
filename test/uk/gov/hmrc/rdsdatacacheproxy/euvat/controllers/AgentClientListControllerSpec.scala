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

import org.mockito.Mockito.*
import play.api.libs.json.Json
import play.api.mvc.*
import play.api.test.Helpers.*
import uk.gov.hmrc.http.SessionId
import uk.gov.hmrc.rdsdatacacheproxy.euvat.actions.EuVatAuthAction
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.requests.AuthenticatedRequest
import uk.gov.hmrc.rdsdatacacheproxy.euvat.base.SpecBase
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{AgentClient, AgentClientList}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.services.AgentClientListService

import scala.concurrent.{ExecutionContext, Future}

class AgentClientListControllerSpec extends SpecBase {
  private class Setup {
    val service = mock[AgentClientListService]
    val auth = new EuVatAuthAction {
      override def parser: BodyParser[AnyContent] = bodyParsers.defaultBodyParser
      override protected def executionContext: ExecutionContext = ec
      override def invokeBlock[A](request: Request[A], block: AuthenticatedRequest[A] => Future[Result]): Future[Result] =
        block(AuthenticatedRequest(request, "agent-credential", SessionId("session-id"), "AgentRefNo", "agent-reference"))
    }
    val controller = new AgentClientListController(auth, service, cc)
  }

  "getAllClients" - {
    "returns clients for the authenticated agent and requested page" in new Setup {
      val clients = AgentClientList(List(AgentClient(Some("Example"), "012345678", Some("reference"))), 11)
      when(service.getAllClients("agent-credential", 10, 10)).thenReturn(Future.successful(clients))
      val result = controller.getAllClients(10, 10)(fakeRequest)
      status(result) mustBe OK
      contentAsJson(result) mustBe Json.toJson(clients)
      verify(service).getAllClients("agent-credential", 10, 10)
    }

    "returns an empty result for an agent with no clients" in new Setup {
      val clients = AgentClientList(Nil, 0)
      when(service.getAllClients("agent-credential", 0, 10)).thenReturn(Future.successful(clients))
      val result = controller.getAllClients(0, 10)(fakeRequest)
      status(result) mustBe OK
      contentAsJson(result) mustBe Json.toJson(clients)
    }

    "rejects invalid pagination without calling the service" in new Setup {
      status(controller.getAllClients(-1, 10)(fakeRequest)) mustBe BAD_REQUEST
      status(controller.getAllClients(0, 0)(fakeRequest)) mustBe BAD_REQUEST
      verifyNoInteractions(service)
    }

    "returns an error when the service fails" in new Setup {
      when(service.getAllClients("agent-credential", 0, 10)).thenReturn(Future.failed(new RuntimeException("database failure")))
      status(controller.getAllClients(0, 10)(fakeRequest)) mustBe INTERNAL_SERVER_ERROR
    }
  }

  "searchClients" - {
    "dispatches each criterion using the authenticated credential" in new Setup {
      val clients = AgentClientList(List(AgentClient(Some("Example"), "012345678", Some("reference"))), 1)
      when(service.getClientsByName("agent-credential", "Example")).thenReturn(Future.successful(clients))
      when(service.getClientByVrn("agent-credential", "012345678")).thenReturn(Future.successful(clients))
      when(service.getClientsByReference("agent-credential", "reference")).thenReturn(Future.successful(clients))

      val nameResult = controller.searchClients(Some(" Example "), None, None)(fakeRequest)
      val vrnResult = controller.searchClients(None, Some("012345678"), None)(fakeRequest)
      val refResult = controller.searchClients(None, None, Some(" reference "))(fakeRequest)
      Seq(nameResult, vrnResult, refResult).foreach { result =>
        status(result) mustBe OK
        contentAsJson(result) mustBe Json.toJson(clients)
      }
      verify(service).getClientsByName("agent-credential", "Example")
      verify(service).getClientByVrn("agent-credential", "012345678")
      verify(service).getClientsByReference("agent-credential", "reference")
    }

    "rejects missing, conflicting, blank and invalid criteria" in new Setup {
      val invalid = Seq(
        (None, None, None),
        (Some("name"), Some("123"), None),
        (Some(" "), None, None),
        (None, None, Some(" ")),
        (None, Some("12x"), None),
        (None, Some("1" * 39), None)
      )
      invalid.foreach { (name, vrn, ref) =>
        status(controller.searchClients(name, vrn, ref)(fakeRequest)) mustBe BAD_REQUEST
      }
      verifyNoInteractions(service)
    }

    "returns an error when the search fails" in new Setup {
      when(service.getClientsByName("agent-credential", "name")).thenReturn(Future.failed(new RuntimeException("database failure")))
      status(controller.searchClients(Some("name"), None, None)(fakeRequest)) mustBe INTERNAL_SERVER_ERROR
    }
  }
}
