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

package uk.gov.hmrc.rdsdatacacheproxy.ct.services.atAGlance

import play.api.Logging
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.atAGlance.CompanyByUtr
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.atAGlance.GetCompanyByUtrRepository

import javax.inject.Inject
import scala.concurrent.Future

class GetCompanyByUtrService @Inject() (getCompanyByUtrRepository: GetCompanyByUtrRepository) extends Logging {

  def getCompanyByUtr(taxRef: Long): Future[CompanyByUtr] = {
    logger.info(s"Calling repository for UTR : $taxRef")
    getCompanyByUtrRepository.getCompanyByUtr(taxRef)
  }
}
