/*
 * Copyright 2025 HM Revenue & Customs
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
import org.scalatest.BeforeAndAfter
import org.scalatest.concurrent.ScalaFutures.convertScalaFuture
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers
import play.api.db.Database
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.TradersKnownFacts

import java.sql.{CallableStatement, ResultSet}
import java.time.LocalDateTime
import scala.concurrent.ExecutionContext.Implicits.global

class EuVatCacheRepositorySpec extends AnyFlatSpec with Matchers with BeforeAndAfter {

  var db: Database = _
  var repository: EuVatCacheRepository = _
  var mockConnection: java.sql.Connection = _
  var mockCallableStatement: CallableStatement = _
  var mockResultSet: ResultSet = _

  before {
    // Mocking the database connection and callable statement
    db                    = mock(classOf[Database])
    mockConnection        = mock(classOf[java.sql.Connection])
    mockCallableStatement = mock(classOf[CallableStatement])
    mockResultSet         = mock(classOf[ResultSet])

    // When db.withConnection is called, it should invoke the passed-in function and return the result
    when(db.withConnection(any())).thenAnswer { invocation =>
      val func = invocation.getArgument(0, classOf[java.sql.Connection => Any])
      func(mockConnection) // Return the result of the lambda function passed to withConnection
    }

    // When prepareCall is invoked on the connection, return the mocked callable statement
    when(mockConnection.prepareCall(any[String])).thenReturn(mockCallableStatement)

    // Initialize the repository with the mocked db connection
    repository = new EuVatCacheRepository(db)
  }

  "getTraderByVrn" should "return KnownFacts with correct data" in {
    // Arrange
    val vrn = "123"

    val knownFactsResponse: TradersKnownFacts =
      TradersKnownFacts(
        123456789,
        Some("TestData"),
        Some("Line 1"),
        Some("Line 2"),
        Some("Line 3"),
        Some("Line 4"),
        Some("Line 5"),
        Some("NE3 9TG"),
        Some("7020"),
        Some(LocalDateTime.of(2025, 1, 11, 10, 38)),
        Some(LocalDateTime.of(2026, 1, 11, 10, 38)),
        Some("N"),
        Some(1)
      )

    // Mocking stored procedure behavior for pTotalRecords and pDDSummary
    when(mockCallableStatement.getInt("p_vrn")).thenReturn(1)
    when(mockCallableStatement.getObject("p_trader", classOf[ResultSet])).thenReturn(mockResultSet)

    // Mock the ResultSet to return the correct data
    when(mockResultSet.next()).thenReturn(true)
    when(mockResultSet.getInt("vat_reg_number")).thenReturn(123456789)
    when(mockResultSet.getString("trader_name")).thenReturn("TestData")
    when(mockResultSet.getString("bus_address_1")).thenReturn("Line 1")
    when(mockResultSet.getString("bus_address_2")).thenReturn("Line 2")
    when(mockResultSet.getString("bus_address_3")).thenReturn("Line 3")
    when(mockResultSet.getString("bus_address_4")).thenReturn("Line 4")
    when(mockResultSet.getString("bus_address_5")).thenReturn("Line 5")
    when(mockResultSet.getString("bus_postcode")).thenReturn("NE3 9TG")
    when(mockResultSet.getString("trade_class")).thenReturn("7020")
    when(mockResultSet.getTimestamp("date_of_reg")).thenReturn(java.sql.Timestamp.valueOf(LocalDateTime.of(2025, 1, 11, 10, 38)))
    when(mockResultSet.getTimestamp("date_of_dereg")).thenReturn(java.sql.Timestamp.valueOf(LocalDateTime.of(2026, 1, 11, 10, 38)))
    when(mockResultSet.getString("missing_trader_ind")).thenReturn("N")
    when(mockResultSet.getInt("ph_sem_trader_ind")).thenReturn(1)

    // Act
    val result = repository.getTraderByVrn(vrn).futureValue

    // Assert
    result shouldBe Some(knownFactsResponse)
  }

  "searchClients" should "use GetClientsByNameSp and map the client cursor" in {
    when(mockCallableStatement.getObject(7, classOf[ResultSet])).thenReturn(mockResultSet)
    when(mockResultSet.next()).thenReturn(true, false)
    when(mockResultSet.getString("TRADER_NAME")).thenReturn("Trader")
    when(mockResultSet.getString("VRN")).thenReturn("099900001")
    when(mockResultSet.getString("AGENT_OWN_REF")).thenReturn("Client001")

    val result = repository
      .searchClients("credId", Some("Trader"), None, None, 0, 30, "ASC")
      .futureValue

    result.totalCount                         shouldBe 1
    result.clients.head.vatRegistrationNumber shouldBe "099900001"
    verify(mockConnection).prepareCall("{call GetClientsByNameSp(?, ?, ?, ?, ?, ?, ?)}")
    verify(mockCallableStatement).setString(1, "credId")
    verify(mockCallableStatement).setString(2, "Trader")
    verify(mockCallableStatement).setInt(5, 0)
  }

  "searchClients" should "use GetClientByVRNSp for a VRN search" in {
    when(mockCallableStatement.getObject(3, classOf[ResultSet])).thenReturn(mockResultSet)
    when(mockResultSet.next()).thenReturn(false)

    repository.searchClients("credId", None, Some("099900001"), None, 0, 30, "ASC").futureValue

    verify(mockConnection).prepareCall("{call GetClientByVRNSp(?, ?, ?)}")
    verify(mockCallableStatement).setString(2, "099900001")
  }

  "searchClients" should "use GetClientsByAgentsOwnRefSp for an agent reference search" in {
    when(mockCallableStatement.getObject(7, classOf[ResultSet])).thenReturn(mockResultSet)
    when(mockResultSet.next()).thenReturn(false)

    repository.searchClients("credId", None, None, Some("Client001"), 0, 30, "DESC").futureValue

    verify(mockConnection).prepareCall("{call GetClientsByAgentsOwnRefSp(?, ?, ?, ?, ?, ?, ?)}")
    verify(mockCallableStatement).setString(2, "Client001")
    verify(mockCallableStatement).setString(6, "DESC")
  }

  "getTraderByVrn" should "return None" in {
    val vrn = "123"
    // Mocking stored procedure behavior for pTotalRecords and pDDSummary
    when(mockCallableStatement.getInt("p_vrn")).thenReturn(1)
    when(mockCallableStatement.getObject("p_trader", classOf[ResultSet])).thenReturn(mockResultSet)

    when(mockResultSet.next()).thenReturn(false)
    val result = repository.getTraderByVrn(vrn).futureValue

    result shouldBe None
  }

  "getClientListDownloadStatus" should "return -1 when an update is required" in {
    val credentialId = "123456"
    val serviceName = "EUVAT"
    val gracePeriod = 14400

    when(mockCallableStatement.getInt("p_status")).thenReturn(-1)

    val result = repository
      .getClientListDownloadStatus(credentialId, serviceName, gracePeriod)
      .futureValue

    result shouldBe -1

    verify(mockCallableStatement).setString("p_credentialId", credentialId)
    verify(mockCallableStatement).setString("p_service", serviceName)
    verify(mockCallableStatement).setInt("p_gracePeriod", gracePeriod)
    verify(mockCallableStatement).registerOutParameter("p_status", OracleTypes.NUMBER)
    verify(mockCallableStatement).execute()
    verify(mockCallableStatement).close()
  }

  "getClientListDownloadStatus" should "return 0 when an update is in progress" in {
    when(mockCallableStatement.getInt("p_status")).thenReturn(0)

    val result = repository
      .getClientListDownloadStatus("123456", "EUVAT", 14400)
      .futureValue

    result shouldBe 0
  }

  "getClientListDownloadStatus" should "return 1 when the last update succeeded" in {
    when(mockCallableStatement.getInt("p_status")).thenReturn(1)

    val result = repository
      .getClientListDownloadStatus("123456", "EUVAT", 14400)
      .futureValue

    result shouldBe 1
  }

  "getClientListDownloadStatus" should "return 2 when the last update failed" in {
    when(mockCallableStatement.getInt("p_status")).thenReturn(2)

    val result = repository
      .getClientListDownloadStatus("123456", "EUVAT", 14400)
      .futureValue

    result shouldBe 2
  }

  "getClientListDownloadStatus" should "pass a custom grace period to the stored procedure" in {
    val credentialId = "123456"
    val serviceName = "EUVAT"
    val gracePeriod = 3600

    when(mockCallableStatement.getInt("p_status")).thenReturn(1)

    val result = repository
      .getClientListDownloadStatus(credentialId, serviceName, gracePeriod)
      .futureValue

    result shouldBe 1

    verify(mockCallableStatement).setInt("p_gracePeriod", gracePeriod)
  }

  "getClientListDownloadStatus" should "propagate database exceptions" in {
    val exception = new java.sql.SQLException("Database error")

    when(mockCallableStatement.execute()).thenThrow(exception)

    val result = repository
      .getClientListDownloadStatus("123456", "EUVAT", 14400)

    val thrown = result.failed.futureValue

    thrown shouldBe exception

    verify(mockCallableStatement).close()
  }

  "getClientListDownloadStatus" should "propagate exceptions when preparing the stored procedure" in {
    val exception = new java.sql.SQLException("Failed to prepare statement")

    when(mockConnection.prepareCall(any[String]))
      .thenThrow(exception)

    val result = repository
      .getClientListDownloadStatus("123456", "EUVAT", 14400)

    result.failed.futureValue shouldBe exception
  }

}
