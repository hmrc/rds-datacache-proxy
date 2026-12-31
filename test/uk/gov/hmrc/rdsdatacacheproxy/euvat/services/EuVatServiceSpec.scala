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
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.TradersKnownFacts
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

  "hasClient" should:

    "return true when the repository finds the client" in:
      when(mockConnector.hasClient("cred-123", "123456789")).thenReturn(Future.successful(true))

      service.hasClient("cred-123", "123456789").futureValue shouldBe true
      verify(mockConnector).hasClient("cred-123", "123456789")

    "return false when the repository does not find the client" in:
      when(mockConnector.hasClient("cred-123", "987654321")).thenReturn(Future.successful(false))

      service.hasClient("cred-123", "987654321").futureValue shouldBe false

    "fail when the repository throws an exception" in:
      val exception = new RuntimeException("Database error")
      when(mockConnector.hasClient("cred-123", "111111111")).thenReturn(Future.failed(exception))

      service.hasClient("cred-123", "111111111").failed.futureValue shouldBe exception
