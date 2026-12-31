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

package uk.gov.hmrc.rdsdatacacheproxy.itutil

import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.stubbing.StubMapping
import play.api.http.Status.{OK, UNAUTHORIZED}
import uk.gov.hmrc.http.SessionKeys

object AuthStub:

  def authorised(): StubMapping =
    stubFor(
      post(urlPathEqualTo("/auth/authorise"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(
              """{
                |  "internalId": "testId",
                |  "allEnrolments": [],
                |  "affinityGroup": "Organisation",
                |  "credentialRole": "User",
                |  "credentials": { "providerId": "testCredId", "providerType": "GovernmentGateway" },
                |  "optionalCredentials": { "providerId": "testCredId", "providerType": "GovernmentGateway" }
                |}""".stripMargin
            )
        )
    )

  def authorisedAgent(euVatEnrolled: Boolean = false): StubMapping = {
    val enrolments =
      if (euVatEnrolled)
        """[
          |  {
          |    "key": "HMCE-VAT-AGNT",
          |    "identifiers": [{ "key": "AgentRefNo", "value": "testAgentRef" }],
          |    "state": "Activated"
          |  }
          |]""".stripMargin
      else "[]"

    stubFor(
      post(urlPathEqualTo("/auth/authorise"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(
              """{
                |  "internalId": "testId",
                |  "allEnrolments": %s,
                |  "affinityGroup": "Agent",
                |  "credentialRole": "User",
                |  "credentials": { "providerId": "testCredId", "providerType": "GovernmentGateway" },
                |  "optionalCredentials": { "providerId": "testCredId", "providerType": "GovernmentGateway" }
                |}""".stripMargin.format(enrolments)
            )
        )
    )
  }

  def authorisedEuVatAgent(): StubMapping =
    stubFor(
      post(urlPathEqualTo("/auth/authorise"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(
              """{
                |  "internalId": "testId",
                |  "allEnrolments": [
                |    {
                |      "key": "HMCE-VAT-AGNT",
                |      "identifiers": [{ "key": "AgentRefNo", "value": "agent-ref" }],
                |      "state": "Activated"
                |    }
                |  ],
                |  "affinityGroup": "Agent",
                |  "credentialRole": "User",
                |  "credentials": { "providerId": "testCredId", "providerType": "GovernmentGateway" },
                |  "optionalCredentials": { "providerId": "testCredId", "providerType": "GovernmentGateway" }
                |}""".stripMargin
            )
        )
    )

  def unauthorised(): StubMapping =
    stubFor(
      post(urlPathMatching("/auth/authorise"))
        .willReturn(
          aResponse()
            .withStatus(UNAUTHORIZED)
            .withBody(s"""MDTP detail="(.+)"""")
            .withHeader(SessionKeys.sessionId, "testSessionId")
        )
    )

  def noTokenReturned(): StubMapping =
    stubFor(
      post(urlPathMatching("/auth/authorise"))
        .willReturn(
          aResponse()
            .withStatus(OK)
            .withBody(s"""{}""")
            .withHeader(SessionKeys.sessionId, "testSessionId")
        )
    )
