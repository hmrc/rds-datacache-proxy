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

import com.google.inject.ImplementedBy
import oracle.jdbc.OracleTypes
import play.api.Logging
import play.api.db.{Database, NamedDatabase}
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.manageClient.{EnqueueClobRequest, EnqueueClobResponse}
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.RepositoryDataSupport

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future, blocking}

@ImplementedBy(classOf[EnqueueClobRepositoryImpl])
trait EnqueueClobRepository {
  def enqueueClob(request: EnqueueClobRequest): Future[EnqueueClobResponse]
}

class EnqueueClobRepositoryImpl @Inject() (
  @NamedDatabase("ct-core") db: Database
)(implicit ec: ExecutionContext)
    extends EnqueueClobRepository
    with RepositoryDataSupport
    with Logging {

  override def enqueueClob(request: EnqueueClobRequest): Future[EnqueueClobResponse] = {
    logger.info("Enqueuing CLOB message")

    Future(blocking {
      db.withConnection { connection =>

        val cs = connection.prepareCall("{call udas_queue.enqueue_clob(?, ?, ?, ?, ?, ?, ?, ?, ?)}")

        try {
          cs.setLong(1, request.messageIdIn)
          cs.setString(2, request.sender)
          cs.setString(3, request.queue)
          cs.setString(4, request.replyQueue)
          cs.setString(5, request.correlationId)
          cs.setString(6, request.filter)
          cs.setString(7, request.key)
          cs.setString(8, request.clob)

          cs.registerOutParameter(9, OracleTypes.NUMBER)

          cs.execute()

          EnqueueClobResponse(messageID = cs.getLong(9))

        } finally { cs.close() }
      }
    })
  }
}
