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

package uk.gov.hmrc.rdsdatacacheproxy.gambling.services

import org.mockito.ArgumentMatchers.eq as eqTo
import org.mockito.Mockito.{reset, verify, verifyNoMoreInteractions, when}
import org.scalatest.matchers.must.Matchers.mustBe
import uk.gov.hmrc.rdsdatacacheproxy.base.SpecBase
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.Regime
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.errors.StatementError.{InvalidPostCode, InvalidRegimeCode, MGDBusinessNotFound, UnexpectedError}
import uk.gov.hmrc.rdsdatacacheproxy.gambling.repositories.MGDBusinessSearchDataSource
import uk.gov.hmrc.rdsdatacacheproxy.shared.utils.GamblingTestUtil.validResponseMGDBusinessSearch

import scala.concurrent.Future

final class MGDBusinessSearchServiceSpec extends SpecBase {

  private val repository = mock[MGDBusinessSearchDataSource]
  private val service = new MGDBusinessSearchService(repository)

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(repository)
  }

  private val validRegime = Regime.MGD
  private val lowercasePostCode = "sw1a 1aa "
  private val normalisedPostCode = "SW1A 1AA"

  "MGDBusinessSearchService#getMGDBusinessSearch" - {

    "return validResponseMGDBusinessSearch when repository succeeds AND normalise input (trim + uppercase) before calling repository" in {
      when(repository.getMGDBusinessSearch(eqTo(validRegime), eqTo(normalisedPostCode), eqTo(1), eqTo(10)))
        .thenReturn(Future.successful(validResponseMGDBusinessSearch))

      val result = service.getMGDBusinessSearch(validRegime.toString, lowercasePostCode, 1, 10).futureValue

      result mustBe Right(validResponseMGDBusinessSearch)
      verify(repository).getMGDBusinessSearch(eqTo(validRegime), eqTo(normalisedPostCode), eqTo(1), eqTo(10))

      verifyNoMoreInteractions(repository)
    }

    "return InvalidRegimeCode and not call repository when Regime input is invalid" in {
      val result = service.getMGDBusinessSearch("INVALID", lowercasePostCode, 1, 10).futureValue
      result mustBe Left(InvalidRegimeCode)
      verifyNoMoreInteractions(repository)
    }

    "return InvalidPostCode and not call repository when postcode input is empty" in {
      val invalidPostCode = ""
      val result = service.getMGDBusinessSearch(validRegime.toString, invalidPostCode, 1, 10).futureValue
      result mustBe Left(InvalidPostCode)
      verifyNoMoreInteractions(repository)
    }

    "return InvalidPostCode and not call repository when postcode contains only whitespace" in {
      val invalidPostCode = "   "
      val result = service.getMGDBusinessSearch(validRegime.toString, invalidPostCode, 1, 10).futureValue
      result mustBe Left(InvalidPostCode)

      verifyNoMoreInteractions(repository)
    }

    "return MGDBusinessNotFound when repository returns no registered businesses" in {
      val emptyResponse = validResponseMGDBusinessSearch.copy(items = Seq.empty, totalRows = BigDecimal(0))
      when(repository.getMGDBusinessSearch(eqTo(validRegime), eqTo(normalisedPostCode), eqTo(1), eqTo(10)))
        .thenReturn(Future.successful(emptyResponse))
      val result = service.getMGDBusinessSearch(validRegime.toString, lowercasePostCode, 1, 10).futureValue
      result mustBe Left(MGDBusinessNotFound)
      verify(repository).getMGDBusinessSearch(eqTo(validRegime), eqTo(normalisedPostCode), eqTo(1), eqTo(10))
      verifyNoMoreInteractions(repository)
    }

    "return UnexpectedError when repository returns a failed Future" in {
      when(
        repository.getMGDBusinessSearch(eqTo(validRegime), eqTo(normalisedPostCode), eqTo(1), eqTo(10))
      ).thenReturn(Future.failed(new RuntimeException("DB failure when calling repo")))

      val result = service.getMGDBusinessSearch(validRegime.toString, lowercasePostCode, 1, 10).futureValue
      result mustBe Left(UnexpectedError)
      verify(repository).getMGDBusinessSearch(eqTo(validRegime), eqTo(normalisedPostCode), eqTo(1), eqTo(10))
      verifyNoMoreInteractions(repository)
    }

    Regime.values.toList.filterNot(_ == Regime.MGD).foreach { regime =>

      s"return InvalidRegimeCode and not call repository for unsupported $regime regime" in {
        val result = service.getMGDBusinessSearch(regime.toString, normalisedPostCode, 1, 10).futureValue
        result mustBe Left(InvalidRegimeCode)
        verifyNoMoreInteractions(repository)
      }
    }
  }
}
