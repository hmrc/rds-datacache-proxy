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

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{times, verify, when}
import play.api.http.Status.{INTERNAL_SERVER_ERROR, OK}
import play.api.libs.json.Json
import play.api.mvc.Result
import play.api.test.Helpers.{contentAsJson, contentType, status}
import uk.gov.hmrc.rdsdatacacheproxy.base.SpecBase
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.manageClient.{EnqueueClobRequest, EnqueueClobResponse}
import uk.gov.hmrc.rdsdatacacheproxy.ct.services.manageClient.EnqueueClobService

import scala.concurrent.Future

class EnqueueClobControllerSpec extends SpecBase {

  private trait Setup {

    val mockService: EnqueueClobService = mock[EnqueueClobService]

    val controller = new EnqueueClobController(cc, fakeAuthAction, mockService)

    val request: EnqueueClobRequest = EnqueueClobRequest(
      messageIdIn   = 12345L,
      sender        = "Portal",
      queue         = "AGTAUTH",
      replyQueue    = "",
      correlationId = "",
      filter        = "RemoveClient",
      key           = "IRAgentID",
      clob          = "123"
    )

    val response: EnqueueClobResponse = EnqueueClobResponse(
      messageID = 12345L
    )
  }

  "enqueueClob" - {

    "should return 200 OK with the generated message ID" in new Setup {

      when(mockService.enqueueClob(any()))
        .thenReturn(Future.successful(response))

      val result: Future[Result] =
        controller.enqueueClob(fakeRequest.withBody(Json.toJson(request)))

      status(result) mustBe OK
      contentType(result) mustBe Some("application/json")
      contentAsJson(result) mustBe Json.toJson(response)

      verify(mockService, times(1)).enqueueClob(any())
    }

    "should return 500 when there is an exception returned from the service" in new Setup {

      when(mockService.enqueueClob(any()))
        .thenReturn(Future.failed(new RuntimeException("Boom")))

      val result: Future[Result] =
        controller.enqueueClob(fakeRequest.withBody(Json.toJson(request)))

      status(result) mustBe INTERNAL_SERVER_ERROR
      contentType(result) mustBe Some("application/json")
      (contentAsJson(result) \ "message").as[String] mustBe "Unexpected error"

      verify(mockService, times(1)).enqueueClob(any())
    }

  }

}
