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
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.mockito.MockitoSugar
import play.api.Application
import play.api.http.Status.*
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{AgentClient, AgentClientList}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.repositories.AgentClientListRepository
import uk.gov.hmrc.rdsdatacacheproxy.itutil.{ApplicationWithWiremock, AuthStub}

import scala.concurrent.Future

class AgentClientListControllerISpec
    extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with MockitoSugar
    with ApplicationWithWiremock {

  private lazy val repository = mock[AgentClientListRepository]
  private val endpoint = "/euvat/agent/client-list"
  private val credentialId = "testCredId"

  override lazy val app: Application =
    new GuiceApplicationBuilder()
      .configure(extraConfig)
      .overrides(bind[AgentClientListRepository].toInstance(repository))
      .build()

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(repository)
  }

  "GET /euvat/agent/client-list" should {
    "return the first page by default using the authenticated credential" in {
      AuthStub.authorisedAgent(euVatEnrolled = true)
      val client = AgentClient(Some("Example Ltd"), "012345678", Some("reference"))
      when(repository.getAllClients(credentialId, 0, 10))
        .thenReturn(Future.successful(AgentClientList(List(client), 21)))

      val response = get(s"$endpoint?credentialId=another-agent").futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
      response.json mustBe Json.obj(
        "clients" -> Json.arr(Json.obj(
          "clientName" -> "Example Ltd",
          "vatRegistrationNumber" -> "012345678",
          "clientReference" -> "reference"
        )),
        "totalCount" -> 21
      )
      verify(repository).getAllClients(credentialId, 0, 10)
      verifyNoMoreInteractions(repository)
    }

    "pass the requested offset and limit through to the repository" in {
      AuthStub.authorisedAgent(euVatEnrolled = true)
      val clients = AgentClientList(List(AgentClient(Some("Second page"), "987654321", None)), 21)
      when(repository.getAllClients(credentialId, 10, 10)).thenReturn(Future.successful(clients))

      val response = get(s"$endpoint?start=10&count=10").futureValue

      response.status mustBe OK
      response.json.as[AgentClientList] mustBe clients
      verify(repository).getAllClients(credentialId, 10, 10)
    }

    "distinguish no authorised clients from an offset beyond the last page" in {
      AuthStub.authorisedAgent(euVatEnrolled = true)
      when(repository.getAllClients(credentialId, 0, 10)).thenReturn(Future.successful(AgentClientList(Nil, 0)))
      when(repository.getAllClients(credentialId, 20, 10)).thenReturn(Future.successful(AgentClientList(Nil, 11)))

      val empty = get(endpoint).futureValue
      val beyondLastPage = get(s"$endpoint?start=20&count=10").futureValue

      empty.status mustBe OK
      empty.json.as[AgentClientList] mustBe AgentClientList(Nil, 0)
      beyondLastPage.status mustBe OK
      beyondLastPage.json.as[AgentClientList] mustBe AgentClientList(Nil, 11)
    }

    "reject invalid pagination without accessing the repository" in {
      AuthStub.authorisedAgent(euVatEnrolled = true)

      get(s"$endpoint?start=-1").futureValue.status mustBe BAD_REQUEST
      get(s"$endpoint?count=0").futureValue.status mustBe BAD_REQUEST
      get(s"$endpoint?start=invalid").futureValue.status mustBe BAD_REQUEST
      verifyNoInteractions(repository)
    }

    "reject authenticated non-agents without accessing the repository" in {
      AuthStub.authorised()
      get(endpoint).futureValue.status mustBe UNAUTHORIZED
      verifyNoInteractions(repository)
    }

    "reject unauthenticated requests without accessing the repository" in {
      AuthStub.unauthorised()
      get(endpoint).futureValue.status mustBe UNAUTHORIZED
      verifyNoInteractions(repository)
    }

    "return an error when the repository fails" in {
      AuthStub.authorisedAgent(euVatEnrolled = true)
      when(repository.getAllClients(credentialId, 0, 10))
        .thenReturn(Future.failed(new RuntimeException("database unavailable")))

      val response = get(endpoint).futureValue
      response.status mustBe INTERNAL_SERVER_ERROR
      (response.json \ "error").as[String] mustBe "Failed to retrieve agent clients"
    }
  }

  "GET /euvat/agent/client-list/search" should {
      "route each search through the authenticated agent's credential" in {
        AuthStub.authorisedAgent(euVatEnrolled = true)
        val clients = AgentClientList(List(AgentClient(Some("Example Ltd"), "012345678", Some("reference"))), 1)
        when(repository.getClientsByName(credentialId, "Example")).thenReturn(Future.successful(clients))
        when(repository.getClientByVrn(credentialId, "012345678")).thenReturn(Future.successful(clients))
        when(repository.getClientsByReference(credentialId, "reference")).thenReturn(Future.successful(clients))

        Seq("name=Example", "vrn=012345678", "reference=reference").foreach { query =>
          val response = get(s"$endpoint/search?$query&credentialId=another-agent").futureValue
          response.status mustBe OK
          response.json.as[AgentClientList] mustBe clients
        }
        verify(repository).getClientsByName(credentialId, "Example")
        verify(repository).getClientByVrn(credentialId, "012345678")
        verify(repository).getClientsByReference(credentialId, "reference")
        verifyNoMoreInteractions(repository)
      }

      "reject invalid searches and unauthorised users" in {
        AuthStub.authorisedAgent(euVatEnrolled = true)
        get(s"$endpoint/search").futureValue.status mustBe BAD_REQUEST
        get(s"$endpoint/search?name=Example&vrn=123").futureValue.status mustBe BAD_REQUEST
        get(s"$endpoint/search?vrn=abc").futureValue.status mustBe BAD_REQUEST
        AuthStub.unauthorised()
        get(s"$endpoint/search?name=Example").futureValue.status mustBe UNAUTHORIZED
        verifyNoInteractions(repository)
    }
  }
}
