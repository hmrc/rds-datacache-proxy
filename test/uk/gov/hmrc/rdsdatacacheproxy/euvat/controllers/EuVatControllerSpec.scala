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

package uk.gov.hmrc.rdsdatacacheproxy.euvat.controllers

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.should.Matchers
import org.scalatest.matchers.should.Matchers.{should, shouldBe}
import org.scalatestplus.mockito.MockitoSugar
import play.api.libs.json.{JsValue, Json}
import play.api.mvc.Result
import play.api.test.Helpers.*
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{ClientSearchResponse, ClientSearchResult, TradersKnownFacts}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.services.EuVatService
import uk.gov.hmrc.rdsdatacacheproxy.euvat.base.SpecBase

import java.time.LocalDateTime
import scala.concurrent.Future

class EuVatControllerSpec extends SpecBase with MockitoSugar {
  "EuVatController" - {

    "searchClients" - {
      "return the clients for a valid name search" in new SetUp {
        val response = ClientSearchResponse(
          List(ClientSearchResult(Some("Trader"), "099900001", Some("Client001"))),
          1
        )

        when(mockEuVatService.searchClients("credId", Some("Trader"), None, None, 0, 30, 0, "ASC"))
          .thenReturn(Future.successful(response))

        val result = controller.searchClients(Some("Trader"), None, None, 0, 30, 0, "ASC")(fakeRequest)

        status(result)        shouldBe OK
        contentAsJson(result) shouldBe Json.toJson(response)
      }

      "reject requests without exactly one criterion" in new SetUp {
        val result = controller.searchClients(Some("Trader"), Some("099900001"), None, 0, 30, 0, "ASC")(fakeRequest)

        status(result) shouldBe BAD_REQUEST
        verifyNoInteractions(mockEuVatService)
      }
    }

    "retrieveTraderKnownFacts" - {
      "return 200 and a successful response when DB returns records" in new SetUp {
        when(mockEuVatService.retrieveTraderByVrn(any[String]))
          .thenReturn(Future.successful(Some(knownFactsResponse)))
        val result: Future[Result] = controller.retrieveTraderByVrn()(fakeRequest)

        status(result)        shouldBe OK
        contentType(result)   shouldBe Some("application/json")
        contentAsJson(result) shouldBe Json.toJson(knownFactsResponse)
      }

      "return 200 and an empty records when no data returned from DB" in new SetUp {
        when(mockEuVatService.retrieveTraderByVrn(any[String]))
          .thenReturn(Future.successful(Some(emptyKnownFactsResponse)))
        val result: Future[Result] = controller.retrieveTraderByVrn()(fakeRequest)

        status(result)        shouldBe OK
        contentAsJson(result) shouldBe Json.toJson(emptyKnownFactsResponse)
      }

      "return 500 and log error when DB call fails" in new SetUp {
        val exception = new RuntimeException("DB error")
        when(mockEuVatService.retrieveTraderByVrn(any[String]))
          .thenReturn(Future.failed(exception))
        val result: Future[Result] = controller.retrieveTraderByVrn()(fakeRequest)

        status(result)        shouldBe INTERNAL_SERVER_ERROR
        contentAsString(result) should include("Failed to retrieve traders known facts")
      }
    }

    "getClientListDownloadStatus" - {

      val credentialId = "123456"
      val serviceName = "EUVAT"
      val gracePeriod = 14400

      "return 200 with status -1 when an update should proceed" in new SetUp {
        when(
          mockEuVatService.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )
        ).thenReturn(Future.successful(-1))

        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )(fakeRequest)

        status(result)        shouldBe OK
        contentType(result)   shouldBe Some("application/json")
        contentAsJson(result) shouldBe Json.obj("status" -> "-1")
      }

      "return 200 with status 0 when an update is in progress" in new SetUp {
        when(
          mockEuVatService.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )
        ).thenReturn(Future.successful(0))

        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )(fakeRequest)

        status(result)        shouldBe OK
        contentAsJson(result) shouldBe Json.obj("status" -> "0")
      }

      "return 200 with status 1 when the last update succeeded" in new SetUp {
        when(
          mockEuVatService.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )
        ).thenReturn(Future.successful(1))

        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )(fakeRequest)

        status(result)        shouldBe OK
        contentAsJson(result) shouldBe Json.obj("status" -> "1")
      }

      "return 200 with status 2 when the last update failed" in new SetUp {
        when(
          mockEuVatService.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )
        ).thenReturn(Future.successful(2))

        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )(fakeRequest)

        status(result)        shouldBe OK
        contentAsJson(result) shouldBe Json.obj("status" -> "2")
      }

      "return 400 when credentialId is empty" in new SetUp {
        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            "",
            serviceName,
            gracePeriod
          )(fakeRequest)

        status(result) shouldBe BAD_REQUEST

        contentAsJson(result) shouldBe Json.obj(
          "error" -> "credentialId and serviceName must be provided"
        )

        verifyNoInteractions(mockEuVatService)
      }

      "return 400 when serviceName is empty" in new SetUp {
        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            credentialId,
            "",
            gracePeriod
          )(fakeRequest)

        status(result) shouldBe BAD_REQUEST

        contentAsJson(result) shouldBe Json.obj(
          "error" -> "credentialId and serviceName must be provided"
        )

        verifyNoInteractions(mockEuVatService)
      }

      "return 400 when credentialId contains only whitespace" in new SetUp {
        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            "   ",
            serviceName,
            gracePeriod
          )(fakeRequest)

        status(result) shouldBe BAD_REQUEST

        verifyNoInteractions(mockEuVatService)
      }

      "return 400 when serviceName contains only whitespace" in new SetUp {
        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            credentialId,
            "   ",
            gracePeriod
          )(fakeRequest)

        status(result) shouldBe BAD_REQUEST

        verifyNoInteractions(mockEuVatService)
      }

      "return 500 when the database call fails" in new SetUp {
        val exception = new RuntimeException("DB error")

        when(
          mockEuVatService.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )
        ).thenReturn(Future.failed(exception))

        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            credentialId,
            serviceName,
            gracePeriod
          )(fakeRequest)

        status(result) shouldBe INTERNAL_SERVER_ERROR

        contentAsJson(result) shouldBe Json.obj(
          "error" -> "Failed to retrieve client list download status"
        )
      }

      "pass a custom grace period to the service" in new SetUp {
        val customGracePeriod = 3600

        when(
          mockEuVatService.getClientListDownloadStatus(
            credentialId,
            serviceName,
            customGracePeriod
          )
        ).thenReturn(Future.successful(1))

        val result: Future[Result] =
          controller.getClientListDownloadStatus(
            credentialId,
            serviceName,
            customGracePeriod
          )(fakeRequest)

        status(result) shouldBe OK

        verify(mockEuVatService).getClientListDownloadStatus(
          credentialId,
          serviceName,
          customGracePeriod
        )
      }

    }

  }

  private class SetUp {
    val mockEuVatService: EuVatService = mock[EuVatService]

    val emptyKnownFactsResponse: TradersKnownFacts =
      TradersKnownFacts(0, None, None, None, None, None, None, None, None, None, None, None)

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

    val controller = new EuVatController(fakeAuthAction, mockEuVatService, cc)

  }
}
