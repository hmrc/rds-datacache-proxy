/*
 * Copyright 2025 HM Revenue & Customs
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

package uk.gov.hmrc.rdsdatacacheproxy.euvat.services

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{ClientSearchResponse, ClientSearchResult, TradersKnownFacts}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.repositories.EuVatCacheRepository

import java.time.LocalDateTime
import scala.concurrent.ExecutionContext.global
import scala.concurrent.{ExecutionContext, Future}

class EuVatServiceSpec extends AnyWordSpec with Matchers with ScalaFutures with MockitoSugar with IntegrationPatience:

  implicit val ec: ExecutionContext = global
  private val mockConnector = mock[EuVatCacheRepository]
  private val service = new EuVatService(mockConnector)

  val emptyKnownFactsResponse: TradersKnownFacts =
    TradersKnownFacts(0, None, None, None, None, None, None, None, None, Some(LocalDateTime.MIN), Some(LocalDateTime.MIN), None)

  val knownFactsResponse: TradersKnownFacts =
    TradersKnownFacts(
      123456789,
      Some("TestData"),
      Some("Line 1"),
      Some("Line 2"),
      Some("Line 3"),
      Some("Line 4"),
      Some("Line 5"),
      Some("NE3 9TG"),
      Some("7020"),
      Some(LocalDateTime.of(2025, 1, 11, 10, 38)),
      Some(LocalDateTime.of(2026, 1, 11, 10, 38)),
      Some("N")
    )

  "EuVatService" should:
    "search clients using the agent credential" in:
      val response = ClientSearchResponse(List(ClientSearchResult(Some("Trader"), "099900001", Some("Client001"))), 1)
      when(mockConnector.searchClientsByName("credId", "Trader", 0, 30, 2, "ASC"))
        .thenReturn(Future.successful(response))

      service.searchClients("credId", Some("Trader"), None, None, 0, 30, 2, "ASC").futureValue shouldBe response
      verify(mockConnector).searchClientsByName("credId", "Trader", 0, 30, 2, "ASC")

    "search clients by VRN" in:
      val response = ClientSearchResponse(Nil, 0)
      when(mockConnector.searchClientsByVrn("credId", "099900001")).thenReturn(Future.successful(response))
      service.searchClients("credId", None, Some("099900001"), None, 0, 30, 1, "ASC").futureValue shouldBe response
      verify(mockConnector).searchClientsByVrn("credId", "099900001")

    "search clients by agent reference" in:
      val response = ClientSearchResponse(Nil, 0)
      when(mockConnector.searchClientsByAgentRef("credId", "Client001", 10, 20, 2, "DESC"))
        .thenReturn(Future.successful(response))
      service.searchClients("credId", None, None, Some("Client001"), 10, 20, 2, "DESC").futureValue shouldBe response
      verify(mockConnector).searchClientsByAgentRef("credId", "Client001", 10, 20, 2, "DESC")

    "reject invalid search criteria" in:
      service.searchClients("credId", None, None, None, 0, 30, 0, "ASC").failed.futureValue shouldBe a[IllegalArgumentException]

    "succeed" when:
      "retrieving no Known facts" in:
        when(mockConnector.getTraderByVrn(any()))
          .thenReturn(Future.successful(Some(emptyKnownFactsResponse)))

        val result = service.retrieveTraderByVrn("123").futureValue
        result shouldBe Some(emptyKnownFactsResponse)

      "retrieving traders known facts" in:
        when(mockConnector.getTraderByVrn(any()))
          .thenReturn(Future.successful(Some(knownFactsResponse)))
        val result = service.retrieveTraderByVrn("123").futureValue
        result shouldBe Some(knownFactsResponse)

    "fail" when:
      "retrieving Direct Debits" in:
        when(mockConnector.getTraderByVrn(any()))
          .thenReturn(Future.failed(new Exception("bang")))

        val result = intercept[Exception](service.retrieveTraderByVrn("123").futureValue)
        result.getMessage should include("bang")

  "getClientListDownloadStatus" should:

    "succeed" when:

      "returning -1 when an update is required" in:
        val credentialId = "123456"
        val serviceName = "EUVAT"
        val gracePeriod = 14400

        when(
          mockConnector.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )
        ).thenReturn(Future.successful(-1))

        val result = service
          .getClientListDownloadStatus(credentialId, serviceName, gracePeriod)
          .futureValue

        result shouldBe -1

      "returning 0 when an update is in progress" in:
        when(
          mockConnector.getClientListDownloadStatus(
            "123456",
            "EUVAT",
            14400
          )
        ).thenReturn(Future.successful(0))

        val result = service
          .getClientListDownloadStatus("123456", "EUVAT", 14400)
          .futureValue

        result shouldBe 0

      "returning 1 when the last update succeeded" in:
        when(
          mockConnector.getClientListDownloadStatus(
            "123456",
            "EUVAT",
            14400
          )
        ).thenReturn(Future.successful(1))

        val result = service
          .getClientListDownloadStatus("123456", "EUVAT", 14400)
          .futureValue

        result shouldBe 1

      "returning 2 when the last update failed" in:
        when(
          mockConnector.getClientListDownloadStatus(
            "123456",
            "EUVAT",
            14400
          )
        ).thenReturn(Future.successful(2))

        val result = service
          .getClientListDownloadStatus("123456", "EUVAT", 14400)
          .futureValue

        result shouldBe 2

      "passing the correct parameters to the repository" in:
        val credentialId = "123456"
        val serviceName = "EUVAT"
        val gracePeriod = 3600

        when(
          mockConnector.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )
        ).thenReturn(Future.successful(1))

        val result = service
          .getClientListDownloadStatus(credentialId, serviceName, gracePeriod)
          .futureValue

        result shouldBe 1

        verify(mockConnector).getClientListDownloadStatus(
          credentialId,
          serviceName,
          gracePeriod
        )

    "fail" when:

      "the repository throws an exception" in:
        val credentialId = "123456"
        val serviceName = "EUVAT"
        val gracePeriod = 14400

        val exception = new RuntimeException("Database error")

        when(
          mockConnector.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )
        ).thenReturn(Future.failed(exception))

        val result = service.getClientListDownloadStatus(
          credentialId,
          serviceName,
          gracePeriod
        )

        val thrown = result.failed.futureValue

        thrown shouldBe exception
