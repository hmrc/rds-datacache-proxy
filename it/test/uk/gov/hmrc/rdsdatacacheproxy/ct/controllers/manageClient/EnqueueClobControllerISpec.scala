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

package uk.gov.hmrc.rdsdatacacheproxy.ct.controllers.manageClient

import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.{Application, inject}
import play.api.http.Status.*
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.manageClient.{EnqueueClobRequest, EnqueueClobResponse}
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.manageClient.EnqueueClobRepository
import uk.gov.hmrc.rdsdatacacheproxy.ct.stub.manageClient.EnqueueClobStubData
import uk.gov.hmrc.rdsdatacacheproxy.itutil.{ApplicationWithWiremock, AuthStub}

import scala.concurrent.Future

class EnqueueClobControllerISpec extends AnyWordSpec with Matchers with ScalaFutures with IntegrationPatience with ApplicationWithWiremock {

  private val endpoint = "/corporation-tax/enqueue-clob"

  class EnqueueClobRepositoryStub extends EnqueueClobRepository {
    override def enqueueClob(request: EnqueueClobRequest): Future[EnqueueClobResponse] = {
      EnqueueClobStubData.enqueueClob(request)
    }
  }

  override lazy val app: Application =
    new GuiceApplicationBuilder()
      .configure(extraConfig)
      .overrides(
        inject.bind[EnqueueClobRepository].toInstance(new EnqueueClobRepositoryStub())
      )
      .build()

  "POST /enqueue-clob (stubbed repo, no DB)" should {

    val validJson = Json.toJson(EnqueueClobStubData.successfulRequest)

    "return 200 with messageID when authorised and JSON is valid" in {
      AuthStub.authorised()

      val response = post(endpoint, validJson).futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
      response.json.as[EnqueueClobResponse] mustBe EnqueueClobStubData.successfulResponse
    }

    "return 200 with another message ID" in {
      AuthStub.authorised()

      val response = post(endpoint, Json.toJson(EnqueueClobStubData.anotherRequest)).futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"
      response.json.as[EnqueueClobResponse] mustBe EnqueueClobStubData.anotherResponse
    }

    "return 500 when the repository stub fails" in {
      AuthStub.authorised()

      val response = post(endpoint, Json.toJson(EnqueueClobStubData.failureRequest)).futureValue

      response.status mustBe INTERNAL_SERVER_ERROR
    }

    "return 401 when there is no active session" in {
      AuthStub.unauthorised()

      val response = post(endpoint, validJson).futureValue

      response.status mustBe UNAUTHORIZED
    }

    "return 400 when JSON is missing required fields" in {
      AuthStub.authorised()

      val invalidJson = Json.obj(
        "messageIdIn" -> 12345,
        "sender" -> "Portal",
        "queue" -> "AGTAUTH"
      )

      val response = post(endpoint, invalidJson).futureValue

      response.status mustBe BAD_REQUEST
    }

    "return 404 for unknown endpoint" in {
      AuthStub.authorised()

      val response = post("/does-not-exist", validJson).futureValue

      response.status mustBe NOT_FOUND
    }
  }
}

