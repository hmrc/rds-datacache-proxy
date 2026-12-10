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

package uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.atAGlance

import com.google.inject.ImplementedBy
import oracle.jdbc.OracleTypes
import play.api.Logging
import play.api.db.{Database, NamedDatabase}
import uk.gov.hmrc.rdsdatacacheproxy.ct.models.atAGlance.{CompanyByUtr, Company}
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.RepositoryDataSupport

import java.sql.*
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future, blocking}

@ImplementedBy(classOf[GetCompanyByUtrRepositoryImpl])
trait GetCompanyByUtrRepository {
  def getCompanyByUtr(taxRef: Long): Future[CompanyByUtr]
}

class GetCompanyByUtrRepositoryImpl @Inject() (
  @NamedDatabase("ct-core") db: Database
)(implicit ec: ExecutionContext)
    extends GetCompanyByUtrRepository
    with RepositoryDataSupport
    with Logging {

  def getCompanyByUtr(taxRef: Long): Future[CompanyByUtr] = {
    val context = s"Invoking repository for utr:$taxRef"
    logger.info(s"Retrieving Company Details by UTR")
    Future(blocking {
      db.withConnection { connection =>

        val cs = connection.prepareCall("{call CT_DC_KF_PK.getCTCompanyByUTR(? ,?)}")

        try {
          cs.setLong(1, taxRef)
          cs.registerOutParameter(2, OracleTypes.CURSOR)

          cs.execute()

          val companyListResponse: List[Company] = processResultSetList(cs, 2, processCompanyList, context)

          CompanyByUtr(
            companyByUtr          = companyListResponse
          )

        } finally {
          cs.close()
        }

      }
    })
  }

  private def processCompanyList(rs: ResultSet): Company = {
    Company(
      utr          = rs.getString("UTR"),
      crn          = Option(rs.getString("CRN")),
      companyName  = Option(rs.getString("company_name")),
      irAgentId    = Option(rs.getString("IR_AGENT_ID")),
      agentOwnRef  = Option(rs.getString("agent_own_ref"))
    )
  }
}
