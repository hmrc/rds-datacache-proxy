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

package uk.gov.hmrc.rdsdatacacheproxy.ct.stub.atAGlance

import uk.gov.hmrc.rdsdatacacheproxy.ct.models.atAGlance.{CompanyByUtr, Company}

object GetCompanyByUtrStubData {

  val emptyCompanyList: CompanyByUtr = CompanyByUtr(
    companyByUtr = List.empty
  )

  val singleCompany: CompanyByUtr = CompanyByUtr(
    companyByUtr = List(
      Company(
        utr = "1234567890",
        crn = Some("01234A"),
        companyName = Some("ABC Limited"),
        irAgentId = Some("123456"),
        agentOwnRef = Some("ABC10")
      )
    )
  )

  val multipleCompanies: CompanyByUtr = CompanyByUtr(
    companyByUtr = List(
      Company(
        utr = "1234567890",
        crn = Some("01234A"),
        companyName = Some("ABC Limited"),
        irAgentId = Some("123456"),
        agentOwnRef = Some("ABC10")
      ),
      Company(
        utr = "4567891234",
        crn = Some("12345B"),
        companyName = Some("DEF Limited"),
        irAgentId = Some("234567"),
        agentOwnRef = Some("DEF10")
      ),
      Company(
        utr = "7891234567",
        crn = Some("34567C"),
        companyName = Some("GHI Limited"),
        irAgentId = Some("345678"),
        agentOwnRef = Some("GHI10")
      )
      
    )
  )

  def getCompanyByUtr(utr: Long): CompanyByUtr = {

    utr match {
      case 1111111111 => emptyCompanyList
      case 1111111112 => singleCompany
      case 1111111113 => throw new RuntimeException("Downstream error")
      case _ => multipleCompanies
    }
  }
}
