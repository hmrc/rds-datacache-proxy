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

package uk.gov.hmrc.rdsdatacacheproxy.gambling.repositories

import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Application
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.{MGDBusinessSearch, Regime}
import uk.gov.hmrc.rdsdatacacheproxy.gambling.stub.MGDBusinessSearchStubData.*

import scala.concurrent.Future
import scala.util.Try

class MGDBusinessSearchDataCacheRepositoryISpec
  extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with GuiceOneAppPerSuite {

  class MGDBusinessSearchRdsStub extends MGDBusinessSearchDataSource {

    override def getMGDBusinessSearch(
                                       regime: Regime,
                                       postCode: String,
                                       pageNo: Int,
                                       pageSize: Int
                                     ): Future[MGDBusinessSearch] =
      Future.fromTry {
        Try {
          require(regime == Regime.MGD)
          getMGDBusinessSearchData(postCode, pageNo, pageSize)
        }
      }
  }

  override lazy val app: Application =
    new GuiceApplicationBuilder()
      .overrides(
        bind[MGDBusinessSearchDataSource].toInstance(new MGDBusinessSearchRdsStub)
      )
      .build()

  private lazy val repository: MGDBusinessSearchDataSource =
    app.injector.instanceOf[MGDBusinessSearchDataSource]

  "getMGDBusinessSearch (stubbed repository)" should {

    "return correct MGDBusinessSearch data" in {
      val result =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 1AA",
          1,
          10
        ).futureValue

      result mustBe getMGDBusinessSearchData("SW1A 1AA")
    }

    "return correct data when pageNo is 1" in {
      val result =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 1AA",
          1,
          10
        ).futureValue

      result mustBe getMGDBusinessSearchData("SW1A 1AA", 1, 10)
    }

    "return consistent results across multiple calls" in {
      val result1 =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 1AA",
          1,
          10
        ).futureValue

      val result2 =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 1AA",
          1,
          10
        ).futureValue

      result1 mustBe result2
    }

    "handle different postcodes independently" in {
      val result1 =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 1AA",
          1,
          10
        ).futureValue

      val result2 =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 2AA",
          1,
          10
        ).futureValue

      result1 must not be result2
    }

    "return empty data when no registered businesses are found" in {
      val result =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 2AA",
          1,
          10
        ).futureValue

      result mustBe getMGDBusinessSearchData("SW1A 2AA")
      result.totalRows mustBe BigDecimal(0)
    }

    "return correct total number of rows" in {
      val result =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 1AA",
          1,
          10
        ).futureValue

      result.totalRows mustBe BigDecimal(22)
    }

    "propagate downstream failure from stub" in {
      val exception =
        repository.getMGDBusinessSearch(
          Regime.MGD,
          "SW1A 3AA",
          1,
          10
        ).failed.futureValue

      exception mustBe a[RuntimeException]
      exception.getMessage must include("Simulated downstream failure")
    }
  }
}
