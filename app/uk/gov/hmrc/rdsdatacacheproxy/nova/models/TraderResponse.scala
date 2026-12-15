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

package uk.gov.hmrc.rdsdatacacheproxy.nova.models

import play.api.libs.json.{Format, Json}

case class TraderResponse(
  vrn: String,
  status: Option[String],
  traderName: Option[String],
  tradingName: Option[String],
  addressLine1: Option[String],
  addressLine2: Option[String],
  addressLine3: Option[String],
  addressLine4: Option[String],
  postcode: Option[String],
  email: Option[String],
  phoneNumber: Option[String],
  mobileNumber: Option[String],
  tradeClass: Option[String],
  tradeClassDescription: Option[String],
  organisationType: Option[String],
  effectiveRegDate: Option[String],
  ceasedDate: Option[String],
  certIssuedDate: Option[String],
  nextReturnPeDate: Option[String],
  returnStagger: Option[String],
  redundant: Option[Boolean],
  insolvent: Option[Boolean],
  insolvencyCode: Option[Int],
  missingTrader: Option[Boolean]
)

object TraderResponse {
  implicit val format: Format[TraderResponse] = Json.format[TraderResponse]
}
