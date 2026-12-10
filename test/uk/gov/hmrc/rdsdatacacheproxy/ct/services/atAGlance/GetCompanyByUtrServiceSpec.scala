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

package uk.gov.hmrc.rdsdatacacheproxy.ct.services.atAGlance

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{times, verify, when}
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.rdsdatacacheproxy.ct.helpers.atAGlance.GetCompanyByUtrHelper
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.atAGlance.GetCompanyByUtrRepository

import scala.concurrent.Future

class GetCompanyByUtrServiceSpec extends AnyFreeSpec with Matchers with ScalaFutures with MockitoSugar with GetCompanyByUtrHelper {

  private trait Setup {

    val mockRepo: GetCompanyByUtrRepository = mock[GetCompanyByUtrRepository]

    val service = new GetCompanyByUtrService(mockRepo)

  }

  "GetCompanyByUtrServiceSpec" - {

    "must return an empty company list" in new Setup {
      when(mockRepo.getCompanyByUtr(any[Long]))
        .thenReturn(Future.successful(emptyCompanyList))

      val result =
        service.getCompanyByUtr(1111111111).futureValue

      result mustBe emptyCompanyList

      verify(mockRepo, times(1))
        .getCompanyByUtr(1111111111)
    }

    "must return a single company" in new Setup {
      when(mockRepo.getCompanyByUtr(any[Long]))
        .thenReturn(Future.successful(singleCompany))

      val result =
        service.getCompanyByUtr(1111111112).futureValue

      result mustBe singleCompany

      verify(mockRepo, times(1))
        .getCompanyByUtr(1111111112)
    }

    "must return multiple companies" in new Setup {
      when(mockRepo.getCompanyByUtr(any[Long]))
        .thenReturn(Future.successful(multipleCompanies))

      val result =
        service.getCompanyByUtr(1234567890).futureValue

      result mustBe multipleCompanies

      verify(mockRepo, times(1))
        .getCompanyByUtr(1234567890)
    }

    "must propagate failure from repository" in new Setup {
      val exception = new RuntimeException("Error")

      when(mockRepo.getCompanyByUtr(any[Long])).thenReturn(Future.failed(exception))

      val result = service.getCompanyByUtr(1111111113).failed.futureValue
      result mustBe exception

      verify(mockRepo, times(1)).getCompanyByUtr(1111111113)
    }
  }
}
