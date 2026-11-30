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

package uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.manageClient

import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Application
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.manageClient.{AllClients, EnqueueClobRequest, EnqueueClobResponse}
import uk.gov.hmrc.rdsdatacacheproxy.ct.stub.manageClient.{EnqueueClobStubData, GetClientsByCrnStubData}
import uk.gov.hmrc.rdsdatacacheproxy.itutil.ApplicationWithWiremock

import scala.concurrent.Future

class EnqueueClobRepositoryISpec
  extends AnyWordSpec
    with Matchers
    with ScalaFutures
    with IntegrationPatience
    with GuiceOneAppPerSuite
    with ApplicationWithWiremock {

  class EnqueueClobStub extends EnqueueClobRepository {
    override def enqueueClob(request: EnqueueClobRequest): Future[EnqueueClobResponse] =
      EnqueueClobStubData.enqueueClob(request)
  }

  override lazy val app: Application =
    new GuiceApplicationBuilder()
      .configure(extraConfig)
      .overrides(bind[EnqueueClobRepository].toInstance(new EnqueueClobStub))
      .build()

  private lazy val repo = app.injector.instanceOf[EnqueueClobRepository]

  "enqueueClob" should {

    "return an EnqueueClobResponse containing the generated message ID" in {

      val request = EnqueueClobStubData.successfulRequest

      val result = repo.enqueueClob(request).futureValue

      result mustBe EnqueueClobStubData.successfulResponse
    }

    "return an EnqueueClobResponse for another request" in {

      val request = EnqueueClobStubData.anotherRequest

      val result = repo.enqueueClob(request).futureValue

      result mustBe EnqueueClobStubData.anotherResponse
    }

    "return downstream failure from stub" in {

      val exception = intercept[RuntimeException] {
        repo.enqueueClob(EnqueueClobStubData.failureRequest).futureValue
      }

      exception.getMessage must include("Downstream error")
    }
  }
}

