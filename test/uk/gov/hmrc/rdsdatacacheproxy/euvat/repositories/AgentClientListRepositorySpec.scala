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
import org.mockito.ArgumentMatchers.*
import org.mockito.Mockito.*
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import play.api.db.Database
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.{AgentClient, AgentClientList}

import java.sql.{CallableStatement, Connection, ResultSet, SQLException}
import scala.concurrent.ExecutionContext.Implicits.global

class AgentClientListRepositorySpec extends AnyFreeSpec with Matchers with ScalaFutures with MockitoSugar {
  private class Setup {
    val db = mock[Database]
    val connection = mock[Connection]
    val statement = mock[CallableStatement]
    val clients = mock[ResultSet]
    val letters = mock[ResultSet]
    when(db.withConnection(any())).thenAnswer { invocation =>
      invocation.getArgument[Connection => Any](0)(connection)
    }
    when(connection.prepareCall(any[String])).thenReturn(statement)
    when(statement.getObject(7, classOf[ResultSet])).thenReturn(clients)
    when(statement.getObject(8, classOf[ResultSet])).thenReturn(letters)
    val repository = new AgentClientListRepository(db)
  }

  "getAllClients" - {
    "binds pagination and sort parameters and maps the client cursor" in new Setup {
      when(statement.getInt(6)).thenReturn(21)
      when(clients.next()).thenReturn(true, true, false)
      when(clients.getString("TRADER_NAME")).thenReturn("Alpha Ltd", "Beta Ltd")
      when(clients.getString("VRN")).thenReturn("012345678", "123456789")
      when(clients.getString("AGENT_OWN_REF")).thenReturn("ref-1", null)

      repository.getAllClients("credential", 10, 10).futureValue mustBe AgentClientList(
        List(AgentClient(Some("Alpha Ltd"), "012345678", Some("ref-1")), AgentClient(Some("Beta Ltd"), "123456789", None)),
        21
      )
      verify(connection).prepareCall("{call EUVAT_CLIENT_SEARCH.get_all_clients(?, ?, ?, ?, ?, ?, ?, ?)}")
      verify(statement).setString(1, "credential")
      verify(statement).setInt(2, 10)
      verify(statement).setInt(3, 10)
      verify(statement).setInt(4, 0)
      verify(statement).setString(5, "ASC")
      verify(statement).registerOutParameter(6, OracleTypes.NUMBER)
      verify(statement).registerOutParameter(7, OracleTypes.CURSOR)
      verify(statement).registerOutParameter(8, OracleTypes.CURSOR)
      verify(clients).close()
      verify(letters).close()
      verify(statement).close()
    }

    "returns an empty list and the total supplied by the database" in new Setup {
      when(statement.getInt(6)).thenReturn(2)
      when(clients.next()).thenReturn(false)
      repository.getAllClients("credential", 10, 10).futureValue mustBe AgentClientList(Nil, 2)
    }

    "propagates database failures and closes the statement" in new Setup {
      when(statement.execute()).thenThrow(new SQLException("database unavailable"))
      repository.getAllClients("credential", 0, 10).failed.futureValue mustBe a[SQLException]
      verify(statement).close()
    }

    "closes the client cursor when reading it fails" in new Setup {
      when(clients.next()).thenThrow(new SQLException("cursor failure"))
      repository.getAllClients("credential", 0, 10).failed.futureValue mustBe a[SQLException]
      verify(clients).close()
      verify(statement).close()
    }
  }
}
