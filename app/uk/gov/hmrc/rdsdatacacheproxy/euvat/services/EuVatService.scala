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

package uk.gov.hmrc.rdsdatacacheproxy.euvat.services

import play.api.Logging
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{ClientSearchResponse, TradersKnownFacts}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.repositories.EuVatCacheRepository

import javax.inject.Inject
import scala.concurrent.Future

class EuVatService @Inject() (euVatCacheRepository: EuVatCacheRepository) extends Logging {

  def searchClients(
    credentialId: String,
    name: Option[String],
    vrn: Option[String],
    agentRef: Option[String],
    start: Int,
    count: Int,
    sort: Int,
    order: String
  ): Future[ClientSearchResponse] =
    (name, vrn, agentRef) match {
      case (Some(value), None, None) => euVatCacheRepository.searchClientsByName(credentialId, value, start, count, sort, order)
      case (None, Some(value), None) => euVatCacheRepository.searchClientsByVrn(credentialId, value)
      case (None, None, Some(value)) => euVatCacheRepository.searchClientsByAgentRef(credentialId, value, start, count, sort, order)
      case _                         => Future.failed(new IllegalArgumentException("Provide exactly one client search criterion"))
    }

  def retrieveTraderByVrn(vrn: String): Future[Option[TradersKnownFacts]] = {
    logger.info(s"Calling repository for VRN: $vrn")

    euVatCacheRepository.getTraderByVrn(vrn)
  }

  def getClientListDownloadStatus(
    credentialId: String,
    service: String,
    gracePeriod: Int
  ): Future[Int] = {
    logger.info(s"Calling repository to retrieve client list download status for service: $service")

    euVatCacheRepository.getClientListDownloadStatus(
      credentialId,
      service,
      gracePeriod
    )
  }
}
