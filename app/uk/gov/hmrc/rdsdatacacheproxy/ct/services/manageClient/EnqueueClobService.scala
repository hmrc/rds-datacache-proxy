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

import play.api.Logging
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.manageClient.{EnqueueClobRequest, EnqueueClobResponse}
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.manageClient.EnqueueClobRepository

import javax.inject.Inject
import scala.concurrent.Future

class EnqueueClobService @Inject() (repo: EnqueueClobRepository) extends Logging {

  def enqueueClob(request: EnqueueClobRequest): Future[EnqueueClobResponse] = {
    logger.info("Calling repository to enqueue CLOB message")

    repo.enqueueClob(request)
  }
}
