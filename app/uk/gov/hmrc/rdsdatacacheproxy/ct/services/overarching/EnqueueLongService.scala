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

package uk.gov.hmrc.rdsdatacacheproxy.ct.services.overarching

import play.api.Logging
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.overarching.{Enqueue, EnqueueLongRequest}
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.overarching.EnqueueLongRepository

import javax.inject.Inject
import scala.concurrent.Future

class EnqueueLongService @Inject() (enqueueLongRepository: EnqueueLongRepository) extends Logging {

  def postEnqueueLong(request: EnqueueLongRequest): Future[Enqueue] = {
    logger.info(
      s"Calling repository for messageIdIn: ${request.messageIdIn}, sender: ${request.sender}, queue: ${request.queue}, replyQueue: ${request.replyQueue}, correlationId: ${request.correlationId}, filter: ${request.filter}, key: ${request.key}, dataType: ${request.dataType} and numberValue: ${request.numberValue}"
    )

    enqueueLongRepository.postEnqueueLong(request)
  }
}
