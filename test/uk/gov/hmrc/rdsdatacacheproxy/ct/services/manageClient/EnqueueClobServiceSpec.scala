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

package uk.gov.hmrc.rdsdatacacheproxy.ct.services.manageClient

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{times, verify, when}
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.manageClient.{EnqueueClobRequest, EnqueueClobResponse}
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.manageClient.EnqueueClobRepository

import scala.concurrent.Future

class EnqueueClobServiceSpec extends AnyFreeSpec with Matchers with ScalaFutures with MockitoSugar {

  private trait Setup {

    val mockRepo: EnqueueClobRepository = mock[EnqueueClobRepository]

    val service = new EnqueueClobService(mockRepo)

    val successfulRequest: EnqueueClobRequest = EnqueueClobRequest(
      messageIdIn   = 12345L,
      sender        = "Portal",
      queue         = "AGTAUTH",
      replyQueue    = "",
      correlationId = "",
      filter        = "RemoveClient",
      key           = "IRAgentID",
      clob          = "123"
    )

    val successfulResponse: EnqueueClobResponse = EnqueueClobResponse(
      messageID = 12345L
    )
  }

  "EnqueueClobService must return EnqueueClobResponse" in new Setup {

    when(mockRepo.enqueueClob(any()))
      .thenReturn(Future.successful(successfulResponse))

    val result: EnqueueClobResponse =
      service.enqueueClob(successfulRequest).futureValue

    result mustBe successfulResponse

    verify(mockRepo, times(1)).enqueueClob(any())
  }

  "EnqueueClobService must propagate failure from repository" in new Setup {

    val exception = new RuntimeException("Failure from Repo")

    when(mockRepo.enqueueClob(any()))
      .thenReturn(Future.failed(exception))

    val result: Throwable =
      service.enqueueClob(successfulRequest).failed.futureValue

    result mustBe exception

    verify(mockRepo, times(1)).enqueueClob(any())
  }

}
