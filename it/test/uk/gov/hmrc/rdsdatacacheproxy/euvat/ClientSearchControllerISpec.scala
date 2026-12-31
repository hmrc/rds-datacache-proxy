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

package uk.gov.hmrc.rdsdatacacheproxy.euvat

import org.mockito.Mockito.*
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.mockito.MockitoSugar
import play.api.Application
import play.api.http.Status.*
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{ClientSearchResponse, ClientSearchResult}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.repositories.EuVatCacheRepository
import uk.gov.hmrc.rdsdatacacheproxy.itutil.{ApplicationWithWiremock, AuthStub}

import scala.concurrent.Future

class ClientSearchControllerISpec
    extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with ApplicationWithWiremock
    with MockitoSugar:

  private lazy val repository = mock[EuVatCacheRepository]
  private val endpoint = "/euvat/agent/client-list/search"
  private val response =
    ClientSearchResponse(
      List(ClientSearchResult(Some("Trader Name"), "099900001", Some("Client001"))),
      1
    )

  override lazy val app: Application =
    new GuiceApplicationBuilder()
      .configure(extraConfig)
      .overrides(bind[EuVatCacheRepository].toInstance(repository))
      .build()

  override def beforeEach(): Unit =
    super.beforeEach()
    reset(repository)

  "GET /euvat/agent/client-list/search" should {
    "search by client name using the authenticated credential" in {
      AuthStub.authorisedEuvatAgent()
      when(repository.searchClients("testCredId", Some("Trader Name"), None, None, 0, 30, "ASC"))
        .thenReturn(Future.successful(response))

      val result =
        get(s"$endpoint?name=Trader%20Name&start=0&count=30&sort=0&order=ASC").futureValue

      result.status mustBe OK
      result.json.as[ClientSearchResponse] mustBe response
      verify(repository).searchClients("testCredId", Some("Trader Name"), None, None, 0, 30, "ASC")
    }

    "search by VRN and preserve leading zeroes" in {
      AuthStub.authorisedEuvatAgent()
      when(repository.searchClients("testCredId", None, Some("099900001"), None, 0, 30, "ASC"))
        .thenReturn(Future.successful(response))

      val result = get(s"$endpoint?vrn=099900001&sort=1").futureValue

      result.status mustBe OK
      result.json.as[ClientSearchResponse].clients.head.vatRegistrationNumber mustBe "099900001"
      verify(repository).searchClients("testCredId", None, Some("099900001"), None, 0, 30, "ASC")
    }

    "search by agent-owned reference" in {
      AuthStub.authorisedEuvatAgent()
      when(repository.searchClients("testCredId", None, None, Some("Client001"), 10, 20, "DESC"))
        .thenReturn(Future.successful(response))

      val result =
        get(s"$endpoint?agent_ref=Client001&start=10&count=20&sort=2&order=DESC").futureValue

      result.status mustBe OK
      verify(repository).searchClients("testCredId", None, None, Some("Client001"), 10, 20, "DESC")
    }

    "reject multiple search criteria" in {
      AuthStub.authorisedEuvatAgent()

      val result = get(s"$endpoint?name=Trader&vrn=099900001").futureValue

      result.status mustBe BAD_REQUEST
      verifyNoInteractions(repository)
    }

    "reject invalid pagination" in {
      AuthStub.authorisedEuvatAgent()

      val result = get(s"$endpoint?name=Trader&start=-1").futureValue

      result.status mustBe BAD_REQUEST
      verifyNoInteractions(repository)
    }

    "return 401 when unauthorised" in {
      AuthStub.unauthorised()

      val result = get(s"$endpoint?name=Trader").futureValue

      result.status mustBe UNAUTHORIZED
      verifyNoInteractions(repository)
    }
  }
