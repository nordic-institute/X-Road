/*
 * The MIT License
 *
 * Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 * Copyright (c) 2018 Estonian Information System Authority (RIA),
 * Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 * Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.niis.xroad.edc.extension.catalog;

import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.identifier.ServiceId;

import org.eclipse.edc.connector.controlplane.catalog.DatasetResolverImpl;
import org.eclipse.edc.connector.controlplane.catalog.spi.ContractDefinitionResolver;
import org.eclipse.edc.connector.controlplane.catalog.spi.Dataset;
import org.eclipse.edc.connector.controlplane.catalog.spi.DistributionResolver;
import org.eclipse.edc.connector.controlplane.catalog.spi.ResolvedContractDefinitions;
import org.eclipse.edc.connector.controlplane.contract.spi.types.offer.ContractDefinition;
import org.eclipse.edc.connector.controlplane.policy.spi.store.PolicyDefinitionStore;
import org.eclipse.edc.participant.spi.ParticipantAgent;
import org.eclipse.edc.participantcontext.spi.service.ParticipantContextService;
import org.eclipse.edc.policy.model.Policy;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.CriterionOperatorRegistry;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.ServiceResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.ds.identity.ParticipantIdentifierScheme;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.serverconf.ServerConfProvider;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.niis.xroad.edc.extension.catalog.ParticipantContextTestFixtures.participantContext;

/**
 * Runs EDC's own dataset resolver, which reads assets in chunks of 1000 ordered by id, against the
 * ServerConf-backed asset store, so the paging queries the resolver sends are answered by the real store.
 */
@ExtendWith(MockitoExtension.class)
class DatasetResolverAgainstServerConfAssetStoreTest {

    private static final int CONTEXT_1_SERVICES = 2600;
    private static final int CONTEXT_2_SERVICES = 1100;
    private static final String POLICY_ID = "catch-all-policy";
    private static final String PROTOCOL = "dataspace-protocol-http";
    private static final ClientId.Conf CONSUMER = ClientId.Conf.create("DEV", "COM", "333");

    private static final ClientId.Conf MEMBER_1 = ClientId.Conf.create("DEV", "COM", "222", "SubsystemA");
    private static final ClientId.Conf MEMBER_2 = ClientId.Conf.create("DEV", "COM", "223", "SubsystemB");
    private static final String MEMBER_1_CTX = ParticipantIdentifierScheme.memberCtxId(ClientId.Conf.create("DEV", "COM", "222"));
    private static final String MEMBER_2_CTX = ParticipantIdentifierScheme.memberCtxId(ClientId.Conf.create("DEV", "COM", "223"));

    @Mock
    private ServerConfProvider serverConfProvider;

    @Mock
    private GlobalConfProvider globalConfProvider;

    @Mock
    private ParticipantContextService participantContextService;

    @Mock
    private PolicyDefinitionStore policyDefinitionStore;

    @Mock
    private DistributionResolver distributionResolver;

    @Mock
    private Monitor monitor;

    private List<ServiceId.Conf> context1Services;
    private List<ServiceId.Conf> context2Services;
    private DatasetResolverImpl datasetResolver;
    private AssetIndexServerConfStore assetStore;
    private CriterionOperatorRegistry registry;

    @BeforeEach
    void setUp() {
        context1Services = services(MEMBER_1, CONTEXT_1_SERVICES);
        context2Services = services(MEMBER_2, CONTEXT_2_SERVICES);
        lenient().when(serverConfProvider.getMembers()).thenReturn(List.of(MEMBER_1, MEMBER_2));
        lenient().when(serverConfProvider.getAllServices(MEMBER_1)).thenReturn(List.copyOf(context1Services));
        lenient().when(serverConfProvider.getAllServices(MEMBER_2)).thenReturn(List.copyOf(context2Services));
        lenient().when(globalConfProvider.getManagementRequestService()).thenReturn(null);
        lenient().when(participantContextService.search(any())).thenReturn(ServiceResult.success(
                List.of(participantContext(MEMBER_1_CTX), participantContext(MEMBER_2_CTX))));
        lenient().when(distributionResolver.getDistributions(any(), any())).thenReturn(List.of());

        var serviceContextResolver = new ServiceContextResolver(globalConfProvider, serverConfProvider, participantContextService);
        var builtins = new BuiltinServiceCatalog(serverConfProvider, false, false, false,
                BuiltinServiceCatalog.DEFAULT_SERVER_PROXY_URL);
        registry = AssetStoreTestSupport.productionLikeRegistry();
        assetStore = new AssetIndexServerConfStore(serverConfProvider, builtins,
                new StoreEnumerationCache<>(true, 60, 1000, "test"), serviceContextResolver, registry);
        datasetResolver = datasetResolverFor(catchAllDefinitionResolver());
    }

    @Test
    void returnsEachContextsFullSetOnceInIdOrder() {
        assertThat(datasetIds(MEMBER_1_CTX)).containsExactlyElementsOf(expectedIds(context1Services));
        assertThat(datasetIds(MEMBER_2_CTX)).containsExactlyElementsOf(expectedIds(context2Services));
    }

    @Test
    void returnsNoAssetOfTheOtherContext() {
        assertThat(datasetIds(MEMBER_1_CTX)).doesNotContainAnyElementsOf(expectedIds(context2Services));
        assertThat(datasetIds(MEMBER_2_CTX)).doesNotContainAnyElementsOf(expectedIds(context1Services));
    }

    @Test
    void listsServicesSelectedByXRoadIdSelectors() {
        var selected = context1Services.subList(0, 5);
        var definitions = selected.stream()
                .map(service -> ContractDefinitionMapper.toContractDefinition(service, CONSUMER, MEMBER_1_CTX))
                .toList();
        var resolver = datasetResolverFor((participantContext, agent) -> new ResolvedContractDefinitions(
                definitions,
                definitions.stream().collect(toMap(ContractDefinition::getAccessPolicyId,
                        definition -> Policy.Builder.newInstance().build()))));

        var ids = resolver.query(participantContext(MEMBER_1_CTX), consumerAgent(), QuerySpec.max(), PROTOCOL)
                .map(Dataset::getId)
                .toList();

        assertThat(ids).containsExactlyElementsOf(expectedIds(selected));
    }

    @Test
    void consumerLikeFilterFailsInsteadOfRunningAPatternOverEveryService() {
        var querySpec = QuerySpec.Builder.newInstance()
                .filter(new Criterion("id", "like", "%svc%%%%%%%%"))
                .build();

        var context = participantContext(MEMBER_1_CTX);
        var agent = consumerAgent();

        assertThatThrownBy(() -> datasetResolver.query(context, agent, querySpec, PROTOCOL).toList())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("like");
    }

    private DatasetResolverImpl datasetResolverFor(ContractDefinitionResolver definitionResolver) {
        return new DatasetResolverImpl(definitionResolver, assetStore, policyDefinitionStore,
                distributionResolver, registry, monitor);
    }

    private List<String> datasetIds(String contextId) {
        return datasetResolver.query(participantContext(contextId), consumerAgent(), QuerySpec.max(), PROTOCOL)
                .map(Dataset::getId)
                .toList();
    }

    private static ParticipantAgent consumerAgent() {
        return new ParticipantAgent("consumer", Map.of(), Map.of());
    }

    private ContractDefinitionResolver catchAllDefinitionResolver() {
        var policy = Policy.Builder.newInstance().build();
        return (participantContext, agent) -> new ResolvedContractDefinitions(
                List.of(ContractDefinition.Builder.newInstance()
                        .id("catch-all")
                        .participantContextId(participantContext.getParticipantContextId())
                        .accessPolicyId(POLICY_ID)
                        .contractPolicyId(POLICY_ID)
                        .build()),
                Map.of(POLICY_ID, policy));
    }

    private static List<String> expectedIds(List<ServiceId.Conf> services) {
        return services.stream()
                .map(ServiceId::asEncodedId)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private static List<ServiceId.Conf> services(ClientId.Conf member, int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> ServiceId.Conf.create(member.getXRoadInstance(), member.getMemberClass(),
                        member.getMemberCode(), member.getSubsystemCode(), serviceCode(i)))
                .toList();
    }

    private static String serviceCode(int i) {
        return switch (i % 5) {
            case 0 -> "svc" + i;
            case 1 -> "Svc" + i;
            case 2 -> "SVC" + i;
            case 3 -> "s" + Integer.toString(i, 36);
            default -> "getVeryLongServiceName" + "x".repeat(i % 17) + i;
        };
    }
}
