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

package uk.gov.hmrc.rdsdatacacheproxy.ct.stub.overarching

import uk.gov.hmrc.rdsdatacacheproxy.ct.models.overarching.{Enqueue, EnqueueLongRequest}
import play.api.libs.json.Json


object EnqueueStubData {

  val enqueue: Enqueue = Enqueue(
    messageID = 100
  )

  val enqueueLongRequest = EnqueueLongRequest(
    messageIdIn = 12345,
    sender = "sender1",
    queue = "queue1",
    replyQueue = "replyQueue1",
    correlationId = "correlationId1",
    filter = "filter1",
    key = "key1",
    dataType = 1,
    numberValue = 1010
  )
  
  val enqueueLongJsonRequest = Json.obj(
    "messageIdIn" -> 12345,
    "sender" -> "sender1",
    "queue" -> "queue1",
    "replyQueue" -> "replyQueue1",
    "correlationId" -> "correlationId1",
    "filter" -> "filter1",
    "key" -> "key1",
    "dataType" -> 1,
    "numberValue" -> 1010
  )

  def postEnqueue(messageIdIn: Int): Enqueue = {
    messageIdIn match {
      case 12345  => enqueue
      case _ => throw new RuntimeException("Downstream error")
    }
  }
}