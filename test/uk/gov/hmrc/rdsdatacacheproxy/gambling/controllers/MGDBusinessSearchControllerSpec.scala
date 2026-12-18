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

package uk.gov.hmrc.rdsdatacacheproxy.gambling.controllers

import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import play.api.libs.json.Json
import play.api.mvc.Result
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.rdsdatacacheproxy.base.SpecBase
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.errors.StatementError.{InvalidPostCode, InvalidRegimeCode, UnexpectedError}
import uk.gov.hmrc.rdsdatacacheproxy.gambling.services.MGDBusinessSearchService
import uk.gov.hmrc.rdsdatacacheproxy.shared.utils.GamblingTestUtil.validResponseMGDBusinessSearch

import scala.concurrent.Future

class MGDBusinessSearchControllerSpec extends SpecBase with MockitoSugar {

  private val validRegime = "mgd"
  private val validPostCode = "SW1A 1AA"

  private trait Setup {
    val mockService: MGDBusinessSearchService =
      mock[MGDBusinessSearchService]

    val controller =
      new MGDBusinessSearchController(mockService, cc)
  }

  "MGDBusinessSearchController#getMGDBusinessSearch" - {
    "returns 200 when service succeeds" in new Setup {

      when(mockService.getMGDBusinessSearch(eqTo(validRegime), eqTo(validPostCode), eqTo(1), eqTo(10))(any()))
        .thenReturn(Future.successful(Right(validResponseMGDBusinessSearch)))

      val req = FakeRequest(GET, s"/gambling/registered-business/$validRegime/SW1A%201AA?pageNo=1&pageSize=10")
      val res: Future[Result] = controller.getMGDBusinessSearch(validRegime, validPostCode, 1, 10)(req)
      status(res) mustBe OK
      contentType(res) mustBe Some(JSON)
      contentAsJson(res) mustBe Json.toJson(validResponseMGDBusinessSearch)

      verify(mockService).getMGDBusinessSearch(eqTo(validRegime), eqTo(validPostCode), eqTo(1), eqTo(10))(any())
      verifyNoMoreInteractions(mockService)
    }

    "returns 200 with empty results when no registered businesses are found" in new Setup {
      val emptyResponse = validResponseMGDBusinessSearch.copy(items = Seq.empty, totalRows = BigDecimal(0))

      when(mockService.getMGDBusinessSearch(eqTo(validRegime), eqTo("SW1A 2AA"), eqTo(1), eqTo(10))(any()))
        .thenReturn(Future.successful(Right(emptyResponse)))

      val req = FakeRequest(GET, s"/gambling/registered-business/$validRegime/SW1A%202AA")
      val res: Future[Result] = controller.getMGDBusinessSearch(validRegime, "SW1A 2AA", 1, 10)(req)
      status(res) mustBe OK
      contentType(res) mustBe Some(JSON)
      contentAsJson(res) mustBe Json.toJson(emptyResponse)

      verify(mockService).getMGDBusinessSearch(eqTo(validRegime), eqTo("SW1A 2AA"), eqTo(1), eqTo(10))(any())
      verifyNoMoreInteractions(mockService)
    }

    "returns 400 when InvalidRegimeCode" in new Setup {
      when(mockService.getMGDBusinessSearch(any(), any(), any(), any())(any())).thenReturn(Future.successful(Left(InvalidRegimeCode)))

      val req = FakeRequest(GET, "/gambling/registered-business/INVALID_REGIME/SW1A%201AA")
      val res: Future[Result] = controller.getMGDBusinessSearch("INVALID_REGIME", validPostCode, 1, 10)(req)
      status(res) mustBe BAD_REQUEST
      contentAsJson(res) mustBe Json.obj("code" -> "INVALID_REGIME_CODE", "message" -> "Invalid Regime Code")

      verify(mockService).getMGDBusinessSearch(eqTo("INVALID_REGIME"), eqTo(validPostCode), eqTo(1), eqTo(10))(any())
    }

    "returns 400 when InvalidPostCode" in new Setup {
      when(mockService.getMGDBusinessSearch(any(), any(), any(), any())(any())).thenReturn(Future.successful(Left(InvalidPostCode)))
      val req = FakeRequest(GET, s"/gambling/registered-business/$validRegime/%20%20")
      val res: Future[Result] = controller.getMGDBusinessSearch(validRegime, "  ", 1, 10)(req)

      status(res) mustBe BAD_REQUEST
      contentAsJson(res) mustBe Json.obj("code" -> "INVALID_POSTCODE", "message" -> InvalidPostCode.message)

      verify(mockService).getMGDBusinessSearch(eqTo(validRegime), eqTo("  "), eqTo(1), eqTo(10))(any())
    }

    "returns 500 when UnexpectedError" in new Setup {
      when(mockService.getMGDBusinessSearch(any(), any(), any(), any())(any())).thenReturn(Future.successful(Left(UnexpectedError)))
      val req = FakeRequest(GET, s"/gambling/registered-business/$validRegime/SW1A%203AA")
      val res: Future[Result] = controller.getMGDBusinessSearch(validRegime, "SW1A 3AA", 1, 10)(req)
      status(res) mustBe INTERNAL_SERVER_ERROR
      contentAsJson(res) mustBe Json.obj("code" -> "UNEXPECTED_ERROR", "message" -> "Unexpected error occurred")
      verify(mockService).getMGDBusinessSearch(eqTo(validRegime), eqTo("SW1A 3AA"), eqTo(1), eqTo(10))(any())
    }

    "passes custom pagination parameters to the service" in new Setup {
      when(mockService.getMGDBusinessSearch(eqTo(validRegime), eqTo(validPostCode), eqTo(2), eqTo(5))(any()))
        .thenReturn(Future.successful(Right(validResponseMGDBusinessSearch)))

      val req = FakeRequest(GET, s"/gambling/registered-business/$validRegime/SW1A%201AA?pageNo=2&pageSize=5")
      val res: Future[Result] = controller.getMGDBusinessSearch(validRegime, validPostCode, 2, 5)(req)

      status(res) mustBe OK
      contentAsJson(res) mustBe Json.toJson(validResponseMGDBusinessSearch)

      verify(mockService).getMGDBusinessSearch(eqTo(validRegime), eqTo(validPostCode), eqTo(2), eqTo(5))(any())
      verifyNoMoreInteractions(mockService)
    }
  }
}
