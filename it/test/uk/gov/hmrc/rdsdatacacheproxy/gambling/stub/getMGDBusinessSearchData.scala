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
              businessName = "Gambling company 1",
              tradingName = "JB",
              address = "1st Floor,Example streetSW1A 1AA"
            ),
            MGDBusinessSearchItem(
              businessName = "Gambling company 2",
              tradingName = "JB2",
              address = "1st Floor,Example streetSW1A 1AA"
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