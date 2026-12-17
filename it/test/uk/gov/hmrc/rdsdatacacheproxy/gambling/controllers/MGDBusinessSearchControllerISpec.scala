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

import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.Application
import play.api.http.Status.*
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.{MGDBusinessSearch, Regime}
import uk.gov.hmrc.rdsdatacacheproxy.gambling.repositories.{AgentDataSource, MGDBusinessSearchDataSource}
import uk.gov.hmrc.rdsdatacacheproxy.gambling.stub.MGDBusinessSearchStubData.*
import uk.gov.hmrc.rdsdatacacheproxy.gambling.stub.AgentRdsStub
import uk.gov.hmrc.rdsdatacacheproxy.itutil.{ApplicationWithWiremock, AuthStub}

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class MGDBusinessSearchControllerISpec extends AnyWordSpec with Matchers with ScalaFutures with IntegrationPatience with ApplicationWithWiremock {

  class MGDBusinessSearchRdsStub extends MGDBusinessSearchDataSource {

    override def getMGDBusinessSearch(
                                       regime: Regime,
                                       postCode: String,
                                       pageNo: Int,
                                       pageSize: Int
                                     ): Future[MGDBusinessSearch] =
      Future {
        require(regime == Regime.MGD)
        getMGDBusinessSearchData(postCode, pageNo, pageSize)
      }
  }

  override lazy val app: Application =
    new GuiceApplicationBuilder()
      .configure(extraConfig)
      .overrides(
        bind[MGDBusinessSearchDataSource].toInstance(new MGDBusinessSearchRdsStub),
        bind[AgentDataSource].toInstance(new AgentRdsStub)
      )
      .build()

  private final val endpoint = "/gambling/registered-business"
  private final val MGD = "mgd"

  "GET /gambling/registered-business (stubbed repo, no DB)" should {

    "return 200 with correct MGDBusinessSearch data" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/SW1A%201AA?pageNo=1&pageSize=10").futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
      response.json.as[MGDBusinessSearch] mustBe
        getMGDBusinessSearchData("SW1A 1AA")
    }

    "return 200 with correct MGDBusinessSearch data when pageNo & pageSize NOT provided" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/SW1A%201AA").futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
      response.json.as[MGDBusinessSearch] mustBe
        getMGDBusinessSearchData("SW1A 1AA")
    }

    "normalise lowercase postcode input" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/sw1a%201aa").futureValue

      response.status mustBe OK
      response.json.as[MGDBusinessSearch] mustBe
        getMGDBusinessSearchData("SW1A 1AA")
    }

    "trim whitespace around postcode" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/%20%20SW1A%201AA%20%20").futureValue

      response.status mustBe OK
      response.json.as[MGDBusinessSearch] mustBe
        getMGDBusinessSearchData("SW1A 1AA")
    }

    "return consistent results across multiple calls" in {
      AuthStub.authorised()

      val res1 =
        get(s"$endpoint/$MGD/SW1A%201AA").futureValue

      val res2 =
        get(s"$endpoint/$MGD/SW1A%201AA").futureValue

      res1.status mustBe OK
      res2.status mustBe OK
      res1.json mustBe res2.json
    }

    "return JSON content type for valid response" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/SW1A%201AA").futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
    }

    "return 400 for invalid regime" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/BAD_REGIME/SW1A%201AA?pageNo=1&pageSize=10").futureValue

      response.status mustBe BAD_REQUEST
      (response.json \ "code").as[String] mustBe "INVALID_REGIME_CODE"
    }

    "return 400 for unsupported regime" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/gbd/SW1A%201AA").futureValue

      response.status mustBe BAD_REQUEST
      (response.json \ "code").as[String] mustBe "INVALID_REGIME_CODE"
    }

    "return 400 for whitespace-only postcode" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/%20%20%20").futureValue

      response.status mustBe BAD_REQUEST
      (response.json \ "code").as[String] mustBe "INVALID_POSTCODE"
    }

    "return 401 when unauthorised" in {
      AuthStub.unauthorised()

      val response =
        get(s"$endpoint/$MGD/SW1A%201AA").futureValue

      response.status mustBe UNAUTHORIZED
    }

    "return 404 for missing postcode" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/").futureValue

      response.status mustBe NOT_FOUND
    }

    "return 404 when no registered businesses are found" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/SW1A%202AA").futureValue

      response.status mustBe NOT_FOUND
      (response.json \ "code").as[String] mustBe "NOT_FOUND"
      (response.json \ "message").as[String] mustBe
        "No registered businesses found for the given postcode"
    }

    "return 500 when stub simulates failure" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/SW1A%203AA").futureValue

      response.status mustBe INTERNAL_SERVER_ERROR
      (response.json \ "code").as[String] mustBe "UNEXPECTED_ERROR"
    }

    "return correct error structure for 500 response" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/$MGD/SW1A%203AA").futureValue

      response.status mustBe INTERNAL_SERVER_ERROR
      (response.json \ "code").as[String] mustBe "UNEXPECTED_ERROR"
      (response.json \ "message").as[String] mustBe "Unexpected error occurred"
    }
  }
}
