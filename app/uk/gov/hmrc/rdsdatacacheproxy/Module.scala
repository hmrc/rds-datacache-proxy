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

package uk.gov.hmrc.rdsdatacacheproxy

import play.api.inject.{Binding, Module as AppModule}
import play.api.{Configuration, Environment}
import uk.gov.hmrc.rdsdatacacheproxy.actions.{AuthAction, DefaultAuthAction}
import uk.gov.hmrc.rdsdatacacheproxy.charities.repositories.{CharitiesDataSource, CharitiesDatacacheRepository}
import uk.gov.hmrc.rdsdatacacheproxy.cis.repositories.{CisDatacacheRepository, CisMonthlyReturnSource}
import uk.gov.hmrc.rdsdatacacheproxy.ct.repositories.{PaymentsCtDataCacheRepository, PaymentsCtDataCacheRepositoryImpl, TaxTransactionsDataCacheRepository, TaxTransactionsDataSource}
import uk.gov.hmrc.rdsdatacacheproxy.euvat.actions.{DefaultEuVatAuthAction, EuVatAuthAction}
import uk.gov.hmrc.rdsdatacacheproxy.gambling.repositories.*
import uk.gov.hmrc.rdsdatacacheproxy.ndds.controllers.DirectDebitController
import uk.gov.hmrc.rdsdatacacheproxy.ndds.repositories.{RdsDataSource, RdsDatacacheRepository, RdsStub}
import uk.gov.hmrc.rdsdatacacheproxy.nova.repositories.{NovaDataSource, NovaDatacacheRepository}
import uk.gov.hmrc.rdsdatacacheproxy.pas.repositories.{ClientListRepository, ClientListSource, PasCisRepository, PasCisSource, PasPayeRepository, PasPayeSource}

class Module extends AppModule:

  override def bindings(
    environment: Environment,
    configuration: Configuration
  ): Seq[Binding[_]] =
    lazy val rdsStubbed = configuration.get[Boolean]("feature-switch.rds-stubbed")
    lazy val datasource = if (rdsStubbed) classOf[RdsStub] else classOf[RdsDatacacheRepository]

    List(
      bind[AuthAction].to(classOf[DefaultAuthAction]),
      bind[EuVatAuthAction].to(classOf[DefaultEuVatAuthAction]),
      bind[DirectDebitController].toSelf,
      bind[RdsDataSource].to(datasource),
      bind[CharitiesDataSource].to(classOf[CharitiesDatacacheRepository]),
      bind[CisMonthlyReturnSource].to(classOf[CisDatacacheRepository]),
      bind[NovaDataSource].to(classOf[NovaDatacacheRepository]),
      bind[GamblingDataSource].to(classOf[GamblingDataCacheRepository]),
      bind[GamblingReturnsDataSource].to(classOf[GamblingReturnsDataCacheRepository]),
      bind[GamblingReallocationsDataSource].to(classOf[GamblingReallocationsDataCacheRepository]),
      bind[AssessmentsDataSource].to(classOf[AssessmentsDataCacheRepository]),
      bind[PenaltiesDataSource].to(classOf[PenaltiesDataCacheRepository]),
      bind[AssessmentsInAbsenceOfReturnsDataSource].to(classOf[AssessmentsInAbsenceOfReturnsDataCacheRepository]),
      bind[RepaymentsDataSource].to(classOf[RepaymentsDataCacheRepository]),
      bind[PaymentsDataSource].to(classOf[PaymentsDataCacheRepository]),
      bind[RepaymentInterestRepaidDataSource].to(classOf[RepaymentInterestRepaidDataCacheRepository]),
      bind[InterestAccruingDataSource].to(classOf[InterestAccruingDataCacheRepository]),
      bind[InterestDataSource].to(classOf[InterestDataCacheRepository]),
      bind[StatementOverviewDataSource].to(classOf[StatementOverviewDataCacheRepository]),
      bind[InterestOverviewDataSource].to(classOf[InterestOverviewDataCacheRepository]),
      bind[InterestAccruingDetailsDataSource].to(classOf[InterestAccruingDetailsDataCacheRepository]),
      bind[RepaymentInterestDetailsDataSource].to(classOf[RepaymentInterestDetailsDataCacheRepository]),
      bind[SubmittedReturnsDataSource].to(classOf[SubmittedReturnsDataCacheRepository]),
      bind[SubmittedReturnSingleDataSource].to(classOf[SubmittedReturnSingleDataCacheRepository]),
      bind[OpenReturnsDataSource].to(classOf[OpenReturnsDataCacheRepository]),
      bind[UpdateStatusPeriodDataSource].to(classOf[UpdateStatusPeriodDataCacheRepository]),
      bind[TaxTransactionsDataSource].to(classOf[TaxTransactionsDataCacheRepository]),
      bind[PartnerDetailsDataSource].to(classOf[PartnerDetailsCacheRepository]),
      bind[LicenceDataSource].to(classOf[LicenceCacheRepository]),
      bind[PaymentsCtDataCacheRepository].to(classOf[PaymentsCtDataCacheRepositoryImpl]),
      bind[AgentDataSource].to(classOf[AgentDatacacheRepository]),
      bind[PasCisSource].to(classOf[PasCisRepository]),
      bind[PasPayeSource].to(classOf[PasPayeRepository]),
      bind[ClientListSource].to(classOf[ClientListRepository]),
      bind[MGDBusinessSearchDataSource].to[MGDBusinessSearchDataCacheRepository]
    )
