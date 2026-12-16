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

package uk.gov.hmrc.rdsdatacacheproxy.euvat.actions

import com.google.inject.{AbstractModule, Guice}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.should.Matchers
import org.scalatestplus.mockito.MockitoSugar
import play.api.libs.json.{JsObject, Json}
import play.api.mvc.{BodyParsers, Results}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.{AuthConnector, MissingBearerToken}
import uk.gov.hmrc.auth.core.authorise.Predicate
import uk.gov.hmrc.auth.core.retrieve.Retrieval
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}
import scala.util.Try

class AgentAuthActionSpec extends AnyFreeSpec with Matchers with MockitoSugar {
  implicit private val ec: ExecutionContext = ExecutionContext.global

  private val credentials = Json.obj("providerId" -> "authenticated-credential", "providerType" -> "GovernmentGateway")

  private class StubAuthConnector(response: Either[Throwable, JsObject]) extends AuthConnector {
    var retrievalNames: Seq[String] = Seq.empty

    override def authorise[A](predicate: Predicate, retrieval: Retrieval[A])(implicit
      hc: HeaderCarrier,
      ec: ExecutionContext
    ): Future[A] = {
      retrievalNames = retrieval.propertyNames
      response match {
        case Right(json) => Future.fromTry(Try(json.as[A](retrieval.reads)))
        case Left(error) => Future.failed(error)
      }
    }
  }

  private def check(response: Either[Throwable, JsObject], expectedStatus: Int, expectedBody: Option[String] = None): Unit = {
    val connector = new StubAuthConnector(response)
    val action = new DefaultAgentAuthAction(connector, mock[BodyParsers.Default])
    var invoked = false
    val result = action.invokeBlock(
      FakeRequest(),
      request => {
        invoked = true
        Future.successful(Results.Ok(request.credentialId))
      }
    )

    status(result) shouldBe expectedStatus
    invoked        shouldBe (expectedStatus == OK)
    expectedBody.foreach(body => contentAsString(result) shouldBe body)
    connector.retrievalNames shouldBe Seq("affinityGroup", "optionalCredentials")
  }

  "AgentAuthAction" - {
    "is available through Guice" in {
      val connector = new StubAuthConnector(Right(Json.obj()))
      val injector = Guice.createInjector(new AbstractModule {
        override def configure(): Unit = {
          bind(classOf[AuthConnector]).toInstance(connector)
          bind(classOf[BodyParsers.Default]).toInstance(mock[BodyParsers.Default])
          bind(classOf[ExecutionContext]).toInstance(ec)
        }
      })

      injector.getInstance(classOf[AgentAuthAction]) shouldBe a[DefaultAgentAuthAction]
    }

    "allows an agent with credentials and no enrolments or session header" in {
      check(
        Right(Json.obj("affinityGroup" -> "Agent", "optionalCredentials" -> credentials)),
        OK,
        Some("authenticated-credential")
      )
    }

    "rejects non-agents and missing affinity groups" in {
      Seq(Some("Individual"), Some("Organisation"), None).foreach { affinity =>
        check(Right(Json.obj("affinityGroup" -> affinity, "optionalCredentials" -> credentials)), UNAUTHORIZED)
      }
    }

    "rejects missing credentials" in {
      check(Right(Json.obj("affinityGroup" -> "Agent")), UNAUTHORIZED)
    }

    "rejects empty credential IDs" in {
      check(
        Right(Json.obj("affinityGroup" -> "Agent", "optionalCredentials" -> Json.obj("providerId" -> " ", "providerType" -> "GovernmentGateway"))),
        UNAUTHORIZED
      )
    }

    "rejects authorisation failures" in {
      check(Left(new MissingBearerToken), UNAUTHORIZED)
    }
  }
}
