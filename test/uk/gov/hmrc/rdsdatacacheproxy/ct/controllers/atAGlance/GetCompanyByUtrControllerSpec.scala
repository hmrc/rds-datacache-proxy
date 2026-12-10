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

package uk.gov.hmrc.rdsdatacacheproxy.ct.controllers.atAGlance

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.should.Matchers
import org.scalatest.matchers.should.Matchers.{should, shouldBe}
import org.scalatestplus.mockito.MockitoSugar
import play.api.libs.json.*
import play.api.mvc.Result
import play.api.test.Helpers.*
import uk.gov.hmrc.rdsdatacacheproxy.base.SpecBase
import uk.gov.hmrc.rdsdatacacheproxy.ct.helpers.atAGlance.GetCompanyByUtrHelper
import uk.gov.hmrc.rdsdatacacheproxy.ct.services.atAGlance.GetCompanyByUtrService

import scala.concurrent.Future

class GetCompanyByUtrControllerSpec extends SpecBase with MockitoSugar with GetCompanyByUtrHelper {

  private class Setup {
    val mockService: GetCompanyByUtrService = mock[GetCompanyByUtrService]
    val controller: GetCompanyByUtrController =
      new GetCompanyByUtrController(cc, fakeAuthAction, mockService)
  }

  "GetCompanyByUtrControllerSpec" - {

    "return a 200 and a successful response for an empty company list" in new Setup {
      when(mockService.getCompanyByUtr(any[Long]))
        .thenReturn(Future.successful(emptyCompanyList))

      val result: Future[Result] =
        controller.getCompanyByUtr(1111111111)(fakeRequest)

      status(result)        shouldBe OK
      contentType(result)   shouldBe Some("application/json")
      contentAsJson(result) shouldBe Json.toJson(emptyCompanyList)

      verify(mockService).getCompanyByUtr(1111111111)
    }

    "return a 200 and a successful response for a single company" in new Setup {
      when(mockService.getCompanyByUtr(any[Long]))
        .thenReturn(Future.successful(singleCompany))

      val result: Future[Result] =
        controller.getCompanyByUtr(1111111112)(fakeRequest)

      status(result)        shouldBe OK
      contentType(result)   shouldBe Some("application/json")
      contentAsJson(result) shouldBe Json.toJson(singleCompany)

      verify(mockService).getCompanyByUtr(1111111112)
    }

    "return a 200 and a successful response for multiple companies" in new Setup {
      when(mockService.getCompanyByUtr(any[Long]))
        .thenReturn(Future.successful(multipleCompanies))

      val result: Future[Result] =
        controller.getCompanyByUtr(1234567890)(fakeRequest)

      status(result)        shouldBe OK
      contentType(result)   shouldBe Some("application/json")
      contentAsJson(result) shouldBe Json.toJson(multipleCompanies)

      verify(mockService).getCompanyByUtr(1234567890)
    }

    "return 500 when the service call fails" in new Setup {
      when(mockService.getCompanyByUtr(any[Long]))
        .thenReturn(Future.failed(new RuntimeException("Error")))

      val result: Future[Result] =
        controller.getCompanyByUtr(1111111111)(fakeRequest)

      status(result)      shouldBe INTERNAL_SERVER_ERROR
      contentType(result) shouldBe Some("application/json")

      verify(mockService).getCompanyByUtr(1111111111)
    }
  }
}
