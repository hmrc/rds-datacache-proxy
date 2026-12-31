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

package uk.gov.hmrc.rdsdatacacheproxy.euvat.repositories

import oracle.jdbc.OracleTypes
import play.api.Logging
import play.api.db.{Database, NamedDatabase}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{ClientSearchResponse, ClientSearchResult, TradersKnownFacts}

import java.sql.ResultSet
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Using

class EuVatCacheRepository @Inject() (@NamedDatabase("euvat") db: Database)(implicit ec: ExecutionContext) extends Logging {

  def searchClients(
    credentialId: String,
    name: Option[String],
    vrn: Option[String],
    agentRef: Option[String],
    start: Int,
    count: Int,
    order: String
  ): Future[ClientSearchResponse] =
    Future {
      db.withConnection { connection =>
        val (sql, bindInputs, bindCursorAt) = (name, vrn, agentRef) match {
          case (Some(value), None, None) =>
            (
              "{call GetClientsByNameSp(?, ?, ?, ?, ?, ?, ?)}",
              (stmt: java.sql.CallableStatement) => {
                stmt.setString(1, credentialId)
                stmt.setString(2, value)
                stmt.setInt(3, start)
                stmt.setInt(4, count)
                stmt.setInt(5, 0)
                stmt.setString(6, order)
              },
              7
            )
          case (None, Some(value), None) =>
            (
              "{call GetClientByVRNSp(?, ?, ?)}",
              (stmt: java.sql.CallableStatement) => {
                stmt.setString(1, credentialId)
                stmt.setString(2, value)
              },
              3
            )
          case (None, None, Some(value)) =>
            (
              "{call GetClientsByAgentsOwnRefSp(?, ?, ?, ?, ?, ?, ?)}",
              (stmt: java.sql.CallableStatement) => {
                stmt.setString(1, credentialId)
                stmt.setString(2, value)
                stmt.setInt(3, start)
                stmt.setInt(4, count)
                stmt.setInt(5, 0)
                stmt.setString(6, order)
              },
              7
            )
          case _ =>
            throw new IllegalArgumentException("Provide exactly one client search criterion")
        }

        Using.resource(connection.prepareCall(sql)) { stmt =>
          bindInputs(stmt)
          stmt.registerOutParameter(bindCursorAt, OracleTypes.CURSOR)
          stmt.execute()

          val rs = stmt.getObject(bindCursorAt, classOf[ResultSet])
          val clients =
            if (rs == null) List.empty
            else
              Using.resource(rs) { cursor =>
                val buffer = scala.collection.mutable.ListBuffer[ClientSearchResult]()
                while (cursor.next()) {
                  buffer += ClientSearchResult(
                    clientName            = Option(cursor.getString("TRADER_NAME")),
                    vatRegistrationNumber = cursor.getString("VRN"),
                    clientReference       = Option(cursor.getString("AGENT_OWN_REF"))
                  )
                }
                buffer.toList
              }

          ClientSearchResponse(clients, clients.size)
        }
      }
    }

  def getTraderByVrn(vrn: String): Future[Option[TradersKnownFacts]] = {
    logger.info(s"Calling stored procedure getTraderByVrn for VRN: $vrn")
    Future {
      db.withConnection { connection =>
        Using.resource(connection.prepareCall("{call EUVAT_FILING_DC_KF.getTraderByVRN(?, ?)}")) { stmt =>
          stmt.setInt("p_vrn", vrn.toInt)
          stmt.registerOutParameter("p_trader", OracleTypes.CURSOR)

          stmt.execute()

          val rs = stmt.getObject("p_trader", classOf[ResultSet])
          Using.resource(rs) { cursor =>
            if (!cursor.next()) {
              logger.warn(s"No trader known facts returned from stored procedure for vrn: $vrn")
              None
            } else {
              Some(
                TradersKnownFacts(
                  vatRegNumber           = cursor.getInt("vat_reg_number"),
                  traderName             = Option(cursor.getString("trader_name")),
                  addressLine1           = Option(cursor.getString("bus_address_1")),
                  addressLine2           = Option(cursor.getString("bus_address_2")),
                  addressLine3           = Option(cursor.getString("bus_address_3")),
                  addressLine4           = Option(cursor.getString("bus_address_4")),
                  addressLine5           = Option(cursor.getString("bus_address_5")),
                  postCode               = Option(cursor.getString("bus_postcode")),
                  tradeClass             = Option(cursor.getString("trade_class")),
                  dateOfRegistration     = Option(cursor.getTimestamp("date_of_reg")).map(_.toLocalDateTime),
                  dateOfDeregistration   = Option(cursor.getTimestamp("date_of_dereg")).map(_.toLocalDateTime),
                  missingTraderIndicator = Option(cursor.getString("missing_trader_ind")),
                  singleMarketIndicator  = Option(cursor.getInt("ph_sem_trader_ind"))
                )
              )
            }
          }
        }

      }

    }
  }

  def getClientListDownloadStatus(
    credentialId: String,
    service: String,
    gracePeriod: Int
  ): Future[Int] = {

    logger.info(
      s"Calling stored procedure getClientListDownloadStatus for service: $service"
    )

    Future {
      db.withConnection { connection =>
        Using.resource(
          connection.prepareCall(
            "{call CLIENT_LIST_STATUS.getClientListDownloadStatus(?, ?, ?, ?)}"
          )
        ) { stmt =>

          stmt.setString("p_credentialId", credentialId)
          stmt.setString("p_service", service)
          stmt.setInt("p_gracePeriod", gracePeriod)

          stmt.registerOutParameter(
            "p_status",
            OracleTypes.NUMBER
          )

          stmt.execute()

          val status = stmt.getInt("p_status")

          logger.info(
            s"getClientListDownloadStatus returned status: $status"
          )

          status
        }
      }
    }
  }
}
