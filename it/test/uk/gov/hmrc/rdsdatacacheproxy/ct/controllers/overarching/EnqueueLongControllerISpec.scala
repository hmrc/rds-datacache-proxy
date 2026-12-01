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

package uk.gov.hmrc.rdsdatacacheproxy.ct.controllers.overarching

import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.Application
import play.api.http.Status.*
import play.api.libs.json.Json
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.overarching.Enqueue
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.overarching.EnqueueLongRepository
import uk.gov.hmrc.rdsdatacacheproxy.ct.stub.overarching.EnqueueStubData
import uk.gov.hmrc.rdsdatacacheproxy.itutil.{ApplicationWithWiremock, AuthStub}

import scala.concurrent.Future

class EnqueueLongControllerISpec extends AnyWordSpec with Matchers with ScalaFutures with IntegrationPatience with ApplicationWithWiremock {

  class EnqueueLongRepositoryStub extends EnqueueLongRepository {
    override def getEnqueueLong(messageIdIn: Long, sender: String, queue: String, replyQueue: String, correlationId: String, filter: String, key: String, dataType: Int, numberValue: Int): Future[Enqueue] = {
      Future.successful(EnqueueStubData.getEnqueue(messageIdIn: Long))
    }
  }

  override lazy val app: Application =
    new GuiceApplicationBuilder()
      .configure(extraConfig)
      .overrides(
        bind[EnqueueLongRepository].toInstance(new EnqueueLongRepositoryStub())
      )
      .build()

  private final val endpoint = "/corporation-tax/enqueue-long"

  "GET /corporation-tax/enqueue-long" should {

    "return 200 and enqueue long" in {
      AuthStub.authorised()

      val response = post(endpoint, validJson).futureValue

      response.status mustBe OK
      response.contentType mustBe "application/json"

      response.json.as[Enqueue] mustBe EnqueueStubData.enqueue
    }

    "return 400 when request is missing required fields" in {
      AuthStub.authorised()

      val missingFieldsEnqueueLongRequest = Json.obj(
        "messageIdIn" -> "12345",
        "sender" -> "sender1",
        "queue" -> "queue1",
        "replyQueue" -> "replyQueue1",
        "correlationId" -> "correlationId1",
        "filter" -> "filter1",
        "key" -> "key1"
      )

      val response = post(endpoint, missingFieldsEnqueueLongRequest).futureValue

      response.status mustBe BAD_REQUEST
      (response.json \ "message").as[String].toLowerCase must include("invalid json")
    }

    "return 401 when unauthorised" in {
      AuthStub.unauthorised()

      val response = post(endpoint, EnqueueStubData.enqueueLongRequest).futureValue

      response.status mustBe UNAUTHORIZED
    }

    "return 404 for incorrect endpoint" in {
      AuthStub.authorised()

      val response = post("/incorrect-endpoint", EnqueueStubData.enqueueLongRequest).futureValue

      response.status mustBe NOT_FOUND
    }

    "return 500 when stub fails" in {
      AuthStub.authorised()

      val response = post(endpoint, EnqueueStubData.enqueueLongRequest).futureValue

      response.status mustBe INTERNAL_SERVER_ERROR
    }
  }

}
