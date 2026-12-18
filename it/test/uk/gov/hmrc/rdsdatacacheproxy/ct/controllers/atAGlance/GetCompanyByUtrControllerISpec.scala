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

import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.Application
import play.api.http.Status.{INTERNAL_SERVER_ERROR, OK, UNAUTHORIZED}
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.atAGlance.CompanyByUtr
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.atAGlance.GetCompanyByUtrRepository
import uk.gov.hmrc.rdsdatacacheproxy.ct.stub.atAGlance.GetCompanyByUtrStubData
import uk.gov.hmrc.rdsdatacacheproxy.itutil.{ApplicationWithWiremock, AuthStub}

import scala.concurrent.Future

class GetCompanyByUtrControllerISpec
  extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with ApplicationWithWiremock {

  class GetCompanyByUtrRepositoryStub extends GetCompanyByUtrRepository {

    override def getCompanyByUtr(utr: Long): Future[CompanyByUtr] = {
      Future.successful(GetCompanyByUtrStubData.getCompanyByUtr(utr)
      )
    }
  }

  override lazy val app: Application =
    new GuiceApplicationBuilder()
      .configure(extraConfig)
      .overrides(
        bind[GetCompanyByUtrRepository].toInstance(new GetCompanyByUtrRepositoryStub())
      )
      .build()

  private final val endpoint = "/corporation-tax"

  "GET /corporation-tax/company-by-tax-reference" should {

    "return 200 and an empty company list" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/company-by-tax-reference/1111111111").futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
      response.json.as[CompanyByUtr] mustBe GetCompanyByUtrStubData.emptyCompanyList
    }

    "return 200 and a single company" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/company-by-tax-reference/1111111112").futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
      response.json.as[CompanyByUtr] mustBe GetCompanyByUtrStubData.singleCompany
    }

    "return 200 and multiple companies" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/company-by-tax-reference/1234567890").futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
      response.json.as[CompanyByUtr] mustBe GetCompanyByUtrStubData.multipleCompanies
    }

    "return 500 when stub fails" in {
      AuthStub.authorised()

      val response =
        get(s"$endpoint/company-by-tax-reference/1111111113").futureValue

      response.status mustBe INTERNAL_SERVER_ERROR
    }
  }
}
