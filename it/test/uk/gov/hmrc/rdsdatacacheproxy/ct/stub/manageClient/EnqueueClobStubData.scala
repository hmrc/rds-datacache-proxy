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

package uk.gov.hmrc.rdsdatacacheproxy.ct.stub.manageClient

import uk.gov.hmrc.rdsdatacacheproxy.ct.models.manageClient.{EnqueueClobRequest, EnqueueClobResponse}

import scala.concurrent.Future

object EnqueueClobStubData {

  val successfulRequest: EnqueueClobRequest = EnqueueClobRequest(
    messageIdIn  = -1L,
    sender       = "Portal",
    queue        = "AGTAUTH",
    replyQueue   = "",
    correlationId = "",
    filter       = "RemoveClient",
    key          = "IRAgentID",
    clob         = "123"
  )

  val successfulResponse: EnqueueClobResponse = EnqueueClobResponse(
    messageID = 10001L
  )

  val anotherRequest: EnqueueClobRequest = EnqueueClobRequest(
    messageIdIn  = -1L,
    sender       = "Portal",
    queue        = "AGTAUTH",
    replyQueue   = "AGTAUTH_REPLY",
    correlationId = "CORR-001",
    filter       = "RemoveClient",
    key          = "IRAgentID",
    clob         = "456"
  )

  val anotherResponse: EnqueueClobResponse = EnqueueClobResponse(
    messageID = 10002L
  )

  val failureRequest: EnqueueClobRequest = EnqueueClobRequest(
    messageIdIn  = -1L,
    sender       = "ERROR",
    queue        = "AGTAUTH",
    replyQueue   = "",
    correlationId = "",
    filter       = "RemoveClient",
    key          = "IRAgentID",
    clob         = "789"
  )

  def enqueueClob(request: EnqueueClobRequest): Future[EnqueueClobResponse] = {
    request match {
      case `successfulRequest` => Future.successful(successfulResponse)
      case `anotherRequest`    => Future.successful(anotherResponse)
      case `failureRequest`    => Future.failed(new RuntimeException("Downstream error"))
    }
  }
}

