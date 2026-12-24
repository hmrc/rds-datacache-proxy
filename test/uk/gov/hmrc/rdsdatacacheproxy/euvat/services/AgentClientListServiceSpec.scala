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

package uk.gov.hmrc.rdsdatacacheproxy.euvat.services

import org.mockito.Mockito.*
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.rdsdatacacheproxy.euvat.models.responses.AgentClientList
import uk.gov.hmrc.rdsdatacacheproxy.euvat.repositories.AgentClientListRepository

import scala.concurrent.Future

class AgentClientListServiceSpec extends AnyFreeSpec with Matchers with ScalaFutures with MockitoSugar {
  "getAllClients passes the agent and page to the repository" in {
    val repository = mock[AgentClientListRepository]
    val result = AgentClientList(Nil, 0)
    when(repository.getAllClients("agent", 20, 10)).thenReturn(Future.successful(result))
    new AgentClientListService(repository).getAllClients("agent", 20, 10).futureValue mustBe result
    verify(repository).getAllClients("agent", 20, 10)
  }

  "getAllClients propagates repository failures" in {
    val repository = mock[AgentClientListRepository]
    val error = new RuntimeException("database failure")
    when(repository.getAllClients("agent", 0, 10)).thenReturn(Future.failed(error))
    new AgentClientListService(repository).getAllClients("agent", 0, 10).failed.futureValue mustBe error
  }

  "search methods pass the agent and criterion to the repository" in {
    val repository = mock[AgentClientListRepository]
    val result = AgentClientList(Nil, 0)
    when(repository.getClientsByName("agent", "name")).thenReturn(Future.successful(result))
    when(repository.getClientByVrn("agent", "123")).thenReturn(Future.successful(result))
    when(repository.getClientsByReference("agent", "reference")).thenReturn(Future.successful(result))
    val service = new AgentClientListService(repository)
    service.getClientsByName("agent", "name").futureValue mustBe result
    service.getClientByVrn("agent", "123").futureValue mustBe result
    service.getClientsByReference("agent", "reference").futureValue mustBe result
    verify(repository).getClientsByName("agent", "name")
    verify(repository).getClientByVrn("agent", "123")
    verify(repository).getClientsByReference("agent", "reference")
  }
}
