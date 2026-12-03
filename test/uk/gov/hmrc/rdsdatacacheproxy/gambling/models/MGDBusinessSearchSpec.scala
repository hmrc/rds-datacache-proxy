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

package uk.gov.hmrc.rdsdatacacheproxy.gambling.models

import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.{JsResult, JsSuccess, Json}
import uk.gov.hmrc.rdsdatacacheproxy.shared.utils.GamblingTestUtil.validResponseMGDBusinessSearch

class MGDBusinessSearchSpec extends AnyWordSpec with Matchers {

  "MGDBusinessSearch JSON format" should {

    "serialize to JSON correctly" in {
      val json = Json.toJson(validResponseMGDBusinessSearch)

      (json \ "totalRows").as[BigDecimal] mustBe BigDecimal(22)
      (json \ "searchDate").as[String] mustBe "2026-03-31"

      (json \ "items").as[Seq[MGDBusinessSearchItem]].size mustBe 2

      val item1 = (json \ "items")(0)
      (item1 \ "businessName").as[String] mustBe "Gambling company 1"
      (item1 \ "tradingName").as[String] mustBe "JB"
      (item1 \ "address").as[String] mustBe "1st Floor,Example street,SW1A 1AA"

      val item2 = (json \ "items")(1)
      (item2 \ "businessName").as[String] mustBe "Gambling company 2"
      (item2 \ "tradingName").as[String] mustBe "JB2"
      (item2 \ "address").as[String] mustBe "1st Floor,Example street,SW1A 1AA"
    }

    "deserialize from JSON correctly" in {
      val json = Json.parse(
        """{
          |  "items": [
          |    {
          |      "businessName": "Gambling company 1",
          |      "tradingName": "JB",
          |      "address": "1st Floor,Example street,SW1A 1AA"
          |    },
          |    {
          |      "businessName": "Gambling company 2",
          |      "tradingName": "JB2",
          |      "address": "1st Floor,Example street,SW1A 1AA"
          |    }
          |  ],
          |  "totalRows": 22,
          |  "searchDate": "2026-03-31"
          |}""".stripMargin
      )

      val result: JsResult[MGDBusinessSearch] = json.validate[MGDBusinessSearch]

      result mustBe JsSuccess(validResponseMGDBusinessSearch)
    }

    "round-trip write then read should return same object" in {
      val json = Json.toJson(validResponseMGDBusinessSearch)
      val parsed = json.as[MGDBusinessSearch]

      parsed mustBe validResponseMGDBusinessSearch
    }

    "fail to deserialize when required fields are missing" in {
      val json = Json.parse(
        """{
          |  "searchDate": "2026-03-31"
          |}""".stripMargin
      )

      val result = json.validate[MGDBusinessSearch]

      result.isError mustBe true
    }

    "fail to deserialize when field types are incorrect" in {
      val json = Json.parse(
        """{
          |  "items": [
          |    {
          |      "businessName": "Gambling company 1",
          |      "tradingName": "JB",
          |      "address": "1st Floor,Example streetSW1A 1AA"
          |    }
          |  ],
          |  "totalRows": true,
          |  "searchDate": "2026-03-31"
          |}""".stripMargin
      )

      val result = json.validate[MGDBusinessSearch]

      result.isError mustBe true
    }

    "deserialize correctly when searchDate is missing" in {
      val json = Json.parse(
        """{
          |  "items": [
          |    {
          |      "businessName": "Gambling company 1",
          |      "tradingName": "JB",
          |      "address": "1st Floor,Example streetSW1A 1AA"
          |    }
          |  ],
          |  "totalRows": 1
          |}""".stripMargin
      )

      val result = json.as[MGDBusinessSearch]

      result.searchDate mustBe None
      result.totalRows mustBe BigDecimal(1)
      result.items.size mustBe 1
    }

    "deserialize correctly when items are empty" in {
      val json = Json.parse(
        """{
          |  "items": [],
          |  "totalRows": 0,
          |  "searchDate": "2026-03-31"
          |}""".stripMargin
      )

      val result = json.as[MGDBusinessSearch]

      result.items mustBe empty
      result.totalRows mustBe BigDecimal(0)
    }

    "deserialize correctly when tradingName is missing" in {
      val json = Json.parse(
        """{
          |  "items": [
          |    {
          |      "businessName": "Gambling company 1",
          |      "address": "1st Floor,Example streetSW1A 1AA"
          |    }
          |  ],
          |  "totalRows": 1,
          |  "searchDate": "2026-03-31"
          |}""".stripMargin
      )

      val result = json.as[MGDBusinessSearch]

      result.items.size mustBe 1
      result.items.head.businessName mustBe Some("Gambling company 1")
      result.items.head.tradingName mustBe None
      result.items.head.address mustBe Some("1st Floor,Example streetSW1A 1AA")
    }

    "deserialize correctly when all business item fields are missing" in {
      val json = Json.parse(
        """{
          |  "items": [{}],
          |  "totalRows": 1,
          |  "searchDate": "2026-03-31"
          |}""".stripMargin
      )

      val result = json.as[MGDBusinessSearch]

      result.items.size mustBe 1
      result.items.head.businessName mustBe None
      result.items.head.tradingName mustBe None
      result.items.head.address mustBe None
    }

  }
}
