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
import play.api.db.{Database, NamedDatabase}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{AgentClient, AgentClientList}

import java.sql.ResultSet
import javax.inject.Inject
import scala.collection.mutable.ListBuffer
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Using

class AgentClientListRepository @Inject() (@NamedDatabase("euvat") db: Database)(implicit ec: ExecutionContext) {
  private def readClients(cursor: ResultSet): List[AgentClient] = {
    val result = ListBuffer.empty[AgentClient]
    while (cursor.next()) {
      result += AgentClient(
        clientName            = Option(cursor.getString("TRADER_NAME")),
        vatRegistrationNumber = cursor.getString("VRN"),
        clientReference       = Option(cursor.getString("AGENT_OWN_REF"))
      )
    }
    result.toList
  }

  def getAllClients(credentialId: String, start: Int, count: Int): Future[AgentClientList] = Future {
    db.withConnection { connection =>
      Using.resource(connection.prepareCall("{call EUVAT_CLIENT_SEARCH.get_all_clients(?, ?, ?, ?, ?, ?, ?, ?)}")) { statement =>
        statement.setString(1, credentialId)
        statement.setInt(2, start)
        statement.setInt(3, count)
        statement.setInt(4, 0)
        statement.setString(5, "ASC")
        statement.registerOutParameter(6, OracleTypes.NUMBER)
        statement.registerOutParameter(7, OracleTypes.CURSOR)
        statement.registerOutParameter(8, OracleTypes.CURSOR)
        statement.execute()

        val totalCount = statement.getInt(6)
        val clients = Using.resource(statement.getObject(7, classOf[ResultSet]))(readClients)
        Using.resource(statement.getObject(8, classOf[ResultSet]))(_ => ())
        AgentClientList(clients, totalCount)
      }
    }
  }

  def getClientsByName(credentialId: String, name: String): Future[AgentClientList] =
    searchPaginated("{call EUVAT_CLIENT_SEARCH.get_clients_by_name(?, ?, ?, ?, ?, ?, ?, ?, ?)}", credentialId, name)

  def getClientsByReference(credentialId: String, reference: String): Future[AgentClientList] =
    searchPaginated("{call EUVAT_CLIENT_SEARCH.get_clients_by_agent_own_ref(?, ?, ?, ?, ?, ?, ?, ?, ?)}", credentialId, reference)

  private def searchPaginated(call: String, credentialId: String, value: String): Future[AgentClientList] = Future {
    db.withConnection { connection =>
      Using.resource(connection.prepareCall(call)) { statement =>
        statement.setString(1, credentialId)
        statement.setString(2, value)
        statement.setInt(3, 0)
        statement.setInt(4, 30)
        statement.setInt(5, 0)
        statement.setString(6, "ASC")
        statement.registerOutParameter(7, OracleTypes.NUMBER)
        statement.registerOutParameter(8, OracleTypes.CURSOR)
        statement.registerOutParameter(9, OracleTypes.CURSOR)
        statement.execute()
        val totalCount = statement.getInt(7)
        Using.resource(statement.getObject(8, classOf[ResultSet])) { _ =>
          Using.resource(statement.getObject(9, classOf[ResultSet])) { cursor =>
            AgentClientList(readClients(cursor), totalCount)
          }
        }
      }
    }
  }

  def getClientByVrn(credentialId: String, vrn: String): Future[AgentClientList] = Future {
    db.withConnection { connection =>
      Using.resource(connection.prepareCall("{call EUVAT_CLIENT_SEARCH.get_client_by_vrn(?, ?, ?, ?)}")) { statement =>
        statement.setString(1, credentialId)
        statement.setBigDecimal(2, new java.math.BigDecimal(vrn))
        statement.registerOutParameter(3, OracleTypes.CURSOR)
        statement.registerOutParameter(4, OracleTypes.CURSOR)
        statement.execute()
        Using.resource(statement.getObject(3, classOf[ResultSet])) { _ =>
          Using.resource(statement.getObject(4, classOf[ResultSet])) { cursor =>
            val clients = readClients(cursor)
            AgentClientList(clients, clients.size)
          }
        }
      }
    }
  }
}
