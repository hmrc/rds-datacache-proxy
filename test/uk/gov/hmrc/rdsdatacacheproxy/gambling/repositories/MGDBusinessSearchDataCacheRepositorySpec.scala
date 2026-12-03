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

import org.mockito.ArgumentMatchers.*
import org.mockito.Mockito.*
import org.scalatest.BeforeAndAfter
import org.scalatest.concurrent.ScalaFutures.convertScalaFuture
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.db.Database
import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.*
import uk.gov.hmrc.rdsdatacacheproxy.gambling.repositories.RepositorySupport.{GTRDatabase, MGDDatabase}
import uk.gov.hmrc.rdsdatacacheproxy.shared.utils.GamblingTestUtil.validResponseMGDBusinessSearch

import java.sql.{CallableStatement, Connection, Date, ResultSet}
import java.time.LocalDate
import scala.concurrent.ExecutionContext.Implicits.global

class MGDBusinessSearchDataCacheRepositorySpec extends AnyWordSpec with Matchers with BeforeAndAfter {

  private var mgdDb: MGDDatabase = _
  private var gtrDb: GTRDatabase = _
  var repository: MGDBusinessSearchDataCacheRepository = _
  private var mgdMockConnection: Connection = _
  private var mockCsMgd: CallableStatement = _
  var addressesRs: ResultSet = _

  before {
    mgdDb             = mock(classOf[Database]).asInstanceOf[MGDDatabase]
    gtrDb             = mock(classOf[Database]).asInstanceOf[GTRDatabase]
    mgdMockConnection = mock(classOf[Connection])
    mockCsMgd         = mock(classOf[CallableStatement])
    addressesRs       = mock(classOf[ResultSet])

    when(mgdDb.underlying.withConnection(any())).thenAnswer { invocation =>
      val fn = invocation.getArgument(0, classOf[Connection => Any])
      fn(mgdMockConnection)
    }

    when(mgdMockConnection.prepareCall("{ call MGD_DC_RTN_PCK.GET_MGD_REGISTERED_BUSINESS(?, ?, ?, ?, ?, ?) }")).thenReturn(mockCsMgd)

    repository = new MGDBusinessSearchDataCacheRepository(
      mgdDb = mgdDb,
      gtrDb = gtrDb
    )
  }

  "getMGDBusinessSearch" should {

    "return MGDBusinessSearch for MGD regime when stored procedure returns data" in {

      val postCode = "SW1A 1AA"

      when(mockCsMgd.getObject(4)).thenReturn(addressesRs)
      when(mockCsMgd.getBigDecimal(5)).thenReturn(java.math.BigDecimal.valueOf(22))
      when(mockCsMgd.getDate(6)).thenReturn(Date.valueOf("2026-03-31"))
      when(addressesRs.next()).thenReturn(true, true, false)
      when(addressesRs.getString("business_name")).thenReturn("Gambling company 1", "Gambling company 2")
      when(addressesRs.getString("trading_name")).thenReturn("JB", "JB2")
      when(addressesRs.getString("address"))
        .thenReturn(
          "1st Floor,Example street,SW1A 1AA",
          "1st Floor,Example street,SW1A 1AA"
        )

      val result = repository.getMGDBusinessSearch(Regime.MGD, postCode, 1, 10).futureValue
      result            shouldBe validResponseMGDBusinessSearch
      result.items.size shouldBe 2
      result.totalRows  shouldBe BigDecimal(22)
      result.searchDate shouldBe Some(LocalDate.of(2026, 3, 31))

      verify(mockCsMgd).setString(1, postCode)
      verify(mockCsMgd).setInt(2, 10)
      verify(mockCsMgd).setInt(3, 1)

      verify(mockCsMgd).registerOutParameter(4, oracle.jdbc.OracleTypes.CURSOR)
      verify(mockCsMgd).registerOutParameter(5, java.sql.Types.NUMERIC)
      verify(mockCsMgd).registerOutParameter(6, java.sql.Types.DATE)

      verify(mockCsMgd).execute()

      verify(mockCsMgd).getObject(4)
      verify(mockCsMgd).getBigDecimal(5)
      verify(mockCsMgd).getDate(6)

      verify(addressesRs, times(3)).next()
      verify(addressesRs, times(2)).getString("business_name")
      verify(addressesRs, times(2)).getString("trading_name")
      verify(addressesRs, times(2)).getString("address")

      verify(addressesRs).close()
      verify(mockCsMgd).close()
    }

    "return empty MGDBusinessSearch when postcode is null and stored procedure returns no data" in {

      val postCode: Null = null

      when(mockCsMgd.getObject(4)).thenReturn(null)
      when(mockCsMgd.getBigDecimal(5)).thenReturn(null)
      when(mockCsMgd.getDate(6)).thenReturn(null)

      val result = repository.getMGDBusinessSearch(Regime.MGD, postCode, 1, 10).futureValue
      result shouldBe MGDBusinessSearch(
        items      = List(),
        totalRows  = BigDecimal(0),
        searchDate = None
      )

      result.items shouldBe empty

      verify(mockCsMgd).setString(1, postCode)
      verify(mockCsMgd).setInt(2, 10)
      verify(mockCsMgd).setInt(3, 1)

      verify(mockCsMgd).registerOutParameter(4, oracle.jdbc.OracleTypes.CURSOR)
      verify(mockCsMgd).registerOutParameter(5, java.sql.Types.NUMERIC)
      verify(mockCsMgd).registerOutParameter(6, java.sql.Types.DATE)

      verify(mockCsMgd).execute()

      verify(mockCsMgd).getObject(4)
      verify(mockCsMgd).getBigDecimal(5)
      verify(mockCsMgd).getDate(6)

      verify(addressesRs, times(0)).next()
      verify(addressesRs, times(0)).getString("business_name")
      verify(addressesRs, times(0)).getString("trading_name")
      verify(addressesRs, times(0)).getString("address")
      verify(addressesRs, times(0)).close()

      verify(mockCsMgd).close()
    }

    "return empty list when MGDBusinessSearch result set is empty" in {

      val postCode = "SW1A 2AA"

      when(mockCsMgd.getObject(4)).thenReturn(addressesRs)
      when(mockCsMgd.getBigDecimal(5)).thenReturn(java.math.BigDecimal.ZERO)
      when(mockCsMgd.getDate(6)).thenReturn(Date.valueOf("2026-03-31"))
      when(addressesRs.next()).thenReturn(false)

      val result = repository.getMGDBusinessSearch(Regime.MGD, postCode, 1, 10).futureValue
      result shouldBe MGDBusinessSearch(
        items      = List(),
        totalRows  = BigDecimal(0),
        searchDate = Some(LocalDate.of(2026, 3, 31))
      )

      verify(mockCsMgd).setString(1, postCode)
      verify(mockCsMgd).setInt(2, 10)
      verify(mockCsMgd).setInt(3, 1)

      verify(mockCsMgd).registerOutParameter(4, oracle.jdbc.OracleTypes.CURSOR)
      verify(mockCsMgd).registerOutParameter(5, java.sql.Types.NUMERIC)
      verify(mockCsMgd).registerOutParameter(6, java.sql.Types.DATE)

      verify(mockCsMgd).execute()

      verify(mockCsMgd).getObject(4)
      verify(mockCsMgd).getBigDecimal(5)
      verify(mockCsMgd).getDate(6)

      verify(addressesRs).next()
      verify(addressesRs, times(0)).getString("business_name")
      verify(addressesRs, times(0)).getString("trading_name")
      verify(addressesRs, times(0)).getString("address")

      verify(addressesRs).close()
      verify(mockCsMgd).close()
    }

    Regime.values.toList.filterNot(_ == Regime.MGD).foreach { regime =>

      s"reject unsupported $regime regime" in {
        val result = repository.getMGDBusinessSearch(regime, "SW1A 1AA", 1, 10).failed.futureValue
        result          shouldBe a[IllegalArgumentException]
        result.getMessage should include("Only MGD regime is supported")

        verifyNoInteractions(mgdMockConnection)
        verifyNoInteractions(mockCsMgd)
        verifyNoInteractions(gtrDb)
      }
    }

    "return MGDBusinessSearch when trading name is null" in {

      val postCode = "SW1A 1AA"

      when(mockCsMgd.getObject(4)).thenReturn(addressesRs)
      when(mockCsMgd.getBigDecimal(5)).thenReturn(java.math.BigDecimal.ONE)
      when(mockCsMgd.getDate(6)).thenReturn(Date.valueOf("2026-03-31"))
      when(addressesRs.next()).thenReturn(true, false)
      when(addressesRs.getString("business_name")).thenReturn("Gambling company 1")
      when(addressesRs.getString("trading_name")).thenReturn(null)
      when(addressesRs.getString("address")).thenReturn("1st Floor,Example street,SW1A 1AA")

      val result = repository.getMGDBusinessSearch(Regime.MGD, postCode, 1, 10).futureValue

      result shouldBe MGDBusinessSearch(
        items = Seq(
          MGDBusinessSearchItem(businessName = Some("Gambling company 1"), tradingName = None, address = Some("1st Floor,Example street,SW1A 1AA"))
        ),
        totalRows  = BigDecimal(1),
        searchDate = Some(LocalDate.of(2026, 3, 31))
      )

      verify(addressesRs).close()
      verify(mockCsMgd).close()
    }

  }
}
