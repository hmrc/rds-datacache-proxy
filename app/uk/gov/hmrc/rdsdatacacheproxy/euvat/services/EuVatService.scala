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
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.TradersKnownFacts
import uk.gov.hmrc.rdsdatacacheproxy.euvat.repositories.EuVatCacheRepository

import javax.inject.Inject
import scala.concurrent.Future

class EuVatService @Inject() (euVatCacheRepository: EuVatCacheRepository) extends Logging {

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

  def hasClient(credentialId: String, vrn: String): Future[Boolean] = {
    logger.info(s"Calling repository to check hasClient for VRN: $vrn")

    euVatCacheRepository.hasClient(credentialId, vrn)
  }

}
