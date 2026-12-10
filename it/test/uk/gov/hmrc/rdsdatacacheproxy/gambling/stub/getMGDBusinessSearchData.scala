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

package uk.gov.hmrc.rdsdatacacheproxy.gambling.stub

import uk.gov.hmrc.rdsdatacacheproxy.gambling.models.{MGDBusinessSearch, MGDBusinessSearchItem}

import java.time.LocalDate

object MGDBusinessSearchStubData {

  def getMGDBusinessSearchData(
                                postCode: String,
                                pageNo: Int = 1,
                                pageSize: Int = 10
                              ): MGDBusinessSearch =
    postCode match {
      case "SW1A 1AA" =>
        MGDBusinessSearch(
          items = Seq(
            MGDBusinessSearchItem(
              businessName = Some("Gambling company 1"),
              tradingName = Some("JB"),
              address = Some("1st Floor,Example streetSW1A 1AA")
            ),
            MGDBusinessSearchItem(
              businessName = Some("Gambling company 2"),
              tradingName = Some("JB2"),
              address = Some("1st Floor,Example streetSW1A 1AA")
            )
          ),
          totalRows = BigDecimal(22),
          searchDate = Some(LocalDate.of(2026, 3, 31))
        )

      case "SW1A 2AA" =>
        MGDBusinessSearch(
          items = Seq.empty,
          totalRows = BigDecimal(0),
          searchDate = Some(LocalDate.of(2026, 3, 31))
        )

      case "SW1A 3AA" =>
        throw new RuntimeException("Simulated downstream failure")

      case _ =>
        MGDBusinessSearch(
          items = Seq.empty,
          totalRows = BigDecimal(0),
          searchDate = Some(LocalDate.of(2026, 3, 31))
        )
    }
}