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

package uk.gov.hmrc.rdsdatacacheproxy.gambling.repositories

import play.api.Logging
import play.api.db.NamedDatabase
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.{MGDBusinessSearch, MGDBusinessSearchItem, Regime}
import uk.gov.hmrc.rdsdatacacheproxy.gambling.repositories.RepositorySupport.{GTRDatabase, MGDDatabase}

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

trait MGDBusinessSearchDataSource {
  def getMGDBusinessSearch(
                            regime: Regime,
                            postCode: String,
                            pageNo: Int,
                            pageSize: Int
                          ): Future[MGDBusinessSearch]

}

@Singleton
class MGDBusinessSearchDataCacheRepository @Inject() (
                                                       @NamedDatabase("gambling") mgdDb: MGDDatabase,
                                                       @NamedDatabase("gambling.gtr") gtrDb: GTRDatabase
                                                     )(implicit
                                                       ec: ExecutionContext
                                                     ) extends MGDBusinessSearchDataSource
  with RepositorySupport
  with Logging {

  override def getMGDBusinessSearch(
                                     regime: Regime,
                                     postCode: String,
                                     pageNo: Int,
                                     pageSize: Int
                                   ): Future[MGDBusinessSearch] =
    Future {
      require(regime == Regime.MGD, "Only MGD regime is supported")

      getDb(regime, mgdDb, gtrDb).underlying.withConnection { connection =>

        val cs = connection.prepareCall(
          "{ call MGD_DC_RTN_PCK.GET_MGD_REGISTERED_BUSINESS(?, ?, ?, ?, ?, ?) }"
        )

        try {
          cs.setString(1, postCode) // IN P_POSTCODE
          cs.setInt(2, pageSize)    // IN P_ROWS_PER_PAGE
          cs.setInt(3, pageNo)      // IN P_PAGE_NO

          cs.registerOutParameter(4, oracle.jdbc.OracleTypes.CURSOR) // OUT P_ADDRESSES
          cs.registerOutParameter(5, java.sql.Types.NUMERIC)       // OUT P_TOTAL_ROWS
          cs.registerOutParameter(6, java.sql.Types.DATE)          // OUT P_SEARCH_DATE

          cs.execute()

          val addresses: List[MGDBusinessSearchItem] = {
            val rs = cs.getObject(4).asInstanceOf[java.sql.ResultSet]

            if (rs == null) Nil
            else {
              try {
                val b = List.newBuilder[MGDBusinessSearchItem]

                while (rs.next()) {
                  val maybeItem =
                    for
                      businessName <- Option(rs.getString("business_name"))
                      tradingName  <- Option(rs.getString("trading_name"))
                      address      <- Option(rs.getString("address"))
                    yield MGDBusinessSearchItem(
                      businessName,
                      tradingName,
                      address
                    )

                  b.addAll(maybeItem.toList)
                }

                b.result()
              } finally closeQuietly(rs)
            }
          }

          MGDBusinessSearch(
            items      = addresses,
            totalRows  = optDecimalFromIndex(5, cs).getOrElse(BigDecimal(0)),
            searchDate = optDate(6, cs)
          )

        } finally {
          closeQuietly(cs)
        }
      }
    }(ec)
}
