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

import oracle.jdbc.OracleTypes
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{mock, times, verify, when}
import org.scalatest.BeforeAndAfter
import org.scalatest.concurrent.ScalaFutures.convertScalaFuture
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.should.Matchers
import play.api.db.Database
import uk.gov.hmrc.rdsdatacacheproxy.ct.helpers.atAGlance.GetCompanyByUtrHelper

import java.sql.{CallableStatement, ResultSet}
import scala.concurrent.ExecutionContext.Implicits.global

class GetCompanyByUtrRepositorySpec extends AnyFreeSpec with Matchers with BeforeAndAfter with GetCompanyByUtrHelper {

  var db: Database = _
  var repo: GetCompanyByUtrRepositoryImpl = _
  var mockConnection: java.sql.Connection = _
  var mockCS: CallableStatement = _
  var rs1: ResultSet = _
  var rs2: ResultSet = _

  before {
    db             = mock(classOf[Database])
    mockConnection = mock(classOf[java.sql.Connection])
    mockCS         = mock(classOf[CallableStatement])
    rs1            = mock(classOf[ResultSet])

    when(db.withConnection(any())).thenAnswer { invocation =>
      val func = invocation.getArgument(0, classOf[java.sql.Connection => Any])
      func(mockConnection)
    }

    when(mockConnection.prepareCall(any[String])).thenReturn(mockCS)

    repo = new GetCompanyByUtrRepositoryImpl(db)
  }

  "getCompanyByUtr" - {

    "return a single company" in {
      when(mockCS.getObject(eqTo(2), eqTo(classOf[ResultSet]))).thenReturn(rs1)

      when(rs1.next()).thenReturn(true, false)

      when(rs1.getString("UTR")).thenReturn("1234567890")
      when(rs1.getString("CRN")).thenReturn("01234A")
      when(rs1.getString("company_name")).thenReturn("ABC Limited")
      when(rs1.getString("IR_AGENT_ID")).thenReturn("123456")
      when(rs1.getString("agent_own_ref")).thenReturn("ABC10")

      val result =
        repo.getCompanyByUtr(1111111111).futureValue

      result shouldBe singleCompany

      verify(mockConnection).prepareCall("{call CT_DC_KF_PK.getCTCompanyByUTR(? ,?)}")

      verify(mockCS).setLong(1, 1111111111)

      verify(mockCS).registerOutParameter(2, OracleTypes.CURSOR)

      verify(mockCS).execute()

      verify(rs1, times(2)).next()

      verify(mockCS).close()
    }

    "return multiple companies" in {
      when(mockCS.getObject(eqTo(2), eqTo(classOf[ResultSet]))).thenReturn(rs1)

      when(rs1.next()).thenReturn(true, true, true, false)

      when(rs1.getString("UTR")).thenReturn("1234567890", "4567891234", "7891234567")
      when(rs1.getString("CRN")).thenReturn("01234A", "12345B", "34567C")
      when(rs1.getString("company_name")).thenReturn("ABC Limited", "DEF Limited", "GHI Limited")
      when(rs1.getString("IR_AGENT_ID")).thenReturn("123456", "234567", "345678")
      when(rs1.getString("agent_own_ref")).thenReturn("ABC10", "DEF10", "GHI10")

      val result =
        repo.getCompanyByUtr(1234567890).futureValue

      result shouldBe multipleCompanies

      verify(mockConnection).prepareCall("{call CT_DC_KF_PK.getCTCompanyByUTR(? ,?)}")
      verify(mockCS).setLong(1, 1234567890)

      verify(mockCS).registerOutParameter(2, OracleTypes.CURSOR)

      verify(mockCS).execute()

      verify(rs1, times(4)).next()

      verify(mockCS).close()
    }

    "return an empty company list" in {
      when(mockCS.getObject(eqTo(2), eqTo(classOf[ResultSet]))).thenReturn(rs1)

      when(rs1.next()).thenReturn(false)

      val result =
        repo.getCompanyByUtr(1111111111).futureValue

      result shouldBe emptyCompanyList

      verify(mockConnection).prepareCall("{call CT_DC_KF_PK.getCTCompanyByUTR(? ,?)}")
      verify(mockCS).setLong(1, 1111111111)

      verify(mockCS).registerOutParameter(2, OracleTypes.CURSOR)

      verify(mockCS).execute()

      verify(rs1, times(1)).next()

      verify(mockCS).close()
    }

    "return None for nullable CRN, company name, ir agent id and agent own ref" in {
      when(mockCS.getObject(eqTo(2), eqTo(classOf[ResultSet]))).thenReturn(rs1)

      when(rs1.next()).thenReturn(true, false)

      when(rs1.getString("UTR")).thenReturn("1234567890")
      when(rs1.getString("CRN")).thenReturn(null)
      when(rs1.getString("company_name")).thenReturn(null)
      when(rs1.getString("IR_AGENT_ID")).thenReturn(null)
      when(rs1.getString("agent_own_ref")).thenReturn(null)

      val result = repo.getCompanyByUtr(1234567890).futureValue

      verify(mockConnection).prepareCall("{call CT_DC_KF_PK.getCTCompanyByUTR(? ,?)}")
      result.companyByUtr.head.crn         shouldBe None
      result.companyByUtr.head.companyName shouldBe None
      result.companyByUtr.head.irAgentId   shouldBe None
      result.companyByUtr.head.agentOwnRef shouldBe None

      verify(mockCS).close()
    }

    "return an exception and close the callable statement" in {
      when(mockCS.execute()).thenThrow(new RuntimeException("DB error"))

      val ex =
        repo.getCompanyByUtr(1123456789).failed.futureValue

      ex.getMessage should include("DB error")

      verify(mockCS).close()
    }
  }
}
