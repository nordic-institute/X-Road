/*
 * The MIT License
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
package org.niis.xroad.common.acme.spring.connectortls;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.acme.AcmeAccountContext;
import org.niis.xroad.common.acme.AcmeClient;
import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;

import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConnectorTlsAcmeServiceTest {

    private static final Set<String> HOSTNAMES = new LinkedHashSet<>(List.of("ss.example.org", "credentials.example.org"));
    private static final String EAB_ALIAS = "dataspace-tls";

    @Mock
    private AcmeClient acmeClient;
    @Mock
    private ConnectorTlsAcmeHostContext hostContext;

    private ConnectorTlsAcmeService connectorTlsAcmeService;

    private ConnectorTlsAcmeService service() {
        if (connectorTlsAcmeService == null) {
            lenient().when(hostContext.getEabAlias()).thenReturn(EAB_ALIAS);
            connectorTlsAcmeService = new ConnectorTlsAcmeService(acmeClient, hostContext);
        }
        return connectorTlsAcmeService;
    }

    @Test
    void enrollShouldOrderUnderTheConfiguredAliasWithNoContactsWhenUnconfigured() {
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo("Test CA", "http://testca:8887");
        byte[] certRequest = {1, 2, 3};
        X509Certificate cert = mock(X509Certificate.class);
        when(acmeClient.orderCertificate(anyCollection(), any(AcmeAccountContext.class), any()))
                .thenReturn(List.of(cert));

        List<X509Certificate> result = service().enroll(caInfo, HOSTNAMES, certRequest);

        assertThat(result).containsExactly(cert);
        ArgumentCaptor<AcmeAccountContext> accountCaptor = ArgumentCaptor.forClass(AcmeAccountContext.class);
        verify(acmeClient).orderCertificate(eq(HOSTNAMES), accountCaptor.capture(), eq(certRequest));

        AcmeAccountContext account = accountCaptor.getValue();
        assertThat(account.accountAlias()).isEqualTo(EAB_ALIAS);
        assertThat(account.caName()).isEqualTo("Test CA");
        assertThat(account.acmeServerDirectoryUrl()).isEqualTo("http://testca:8887");
        assertThat(account.certificateProfileId()).isNull();
        assertThat(account.contacts()).isEmpty();
    }

    @Test
    void enrollShouldCarryTheConfiguredConnectorTlsCertificateProfileIdThrough() {
        ApprovedConnectorTlsCAInfo caInfo = new ApprovedConnectorTlsCAInfo("Test CA", null, List.of(), "http://testca:8887",
                null, "ds-tls-profile-id");
        when(acmeClient.orderCertificate(anyCollection(), any(AcmeAccountContext.class), any()))
                .thenReturn(List.of(mock(X509Certificate.class)));

        service().enroll(caInfo, HOSTNAMES, new byte[]{1, 2, 3});

        ArgumentCaptor<AcmeAccountContext> accountCaptor = ArgumentCaptor.forClass(AcmeAccountContext.class);
        verify(acmeClient).orderCertificate(anyCollection(), accountCaptor.capture(), any());
        assertThat(accountCaptor.getValue().certificateProfileId()).isEqualTo("ds-tls-profile-id");
    }

    @Test
    void enrollShouldPassTheConfiguredAccountContacts() {
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo("Test CA", "http://testca:8887");
        when(hostContext.getAccountContacts()).thenReturn(List.of("dstls@example.org"));
        when(acmeClient.orderCertificate(anyCollection(), any(AcmeAccountContext.class), any()))
                .thenReturn(List.of(mock(X509Certificate.class)));

        service().enroll(caInfo, HOSTNAMES, new byte[]{1, 2, 3});

        ArgumentCaptor<AcmeAccountContext> accountCaptor = ArgumentCaptor.forClass(AcmeAccountContext.class);
        verify(acmeClient).orderCertificate(eq(HOSTNAMES), accountCaptor.capture(), any());
        assertThat(accountCaptor.getValue().contacts()).containsExactly("dstls@example.org");
    }

    @Test
    void renewShouldReferenceTheCurrentCertificateUnderTheConfiguredAlias() {
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo("Test CA", "http://testca:8887");
        X509Certificate currentCertificate = mock(X509Certificate.class);
        byte[] certRequest = {4, 5, 6};
        X509Certificate newCert = mock(X509Certificate.class);
        when(acmeClient.renewCertificate(any(AcmeAccountContext.class), anyCollection(), any(), any())).thenReturn(List.of(newCert));

        List<X509Certificate> result = service().renew(caInfo, HOSTNAMES, currentCertificate, certRequest);

        assertThat(result).containsExactly(newCert);
        ArgumentCaptor<AcmeAccountContext> accountCaptor = ArgumentCaptor.forClass(AcmeAccountContext.class);
        verify(acmeClient).renewCertificate(accountCaptor.capture(), eq(HOSTNAMES), eq(currentCertificate), eq(certRequest));
        assertThat(accountCaptor.getValue().accountAlias()).isEqualTo(EAB_ALIAS);
    }

    @Test
    void renewShouldPassTheConfiguredAccountContacts() {
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo("Test CA", "http://testca:8887");
        when(hostContext.getAccountContacts()).thenReturn(List.of("dstls@example.org"));
        when(acmeClient.renewCertificate(any(AcmeAccountContext.class), anyCollection(), any(), any()))
                .thenReturn(List.of(mock(X509Certificate.class)));

        service().renew(caInfo, HOSTNAMES, mock(X509Certificate.class), new byte[]{4, 5, 6});

        ArgumentCaptor<AcmeAccountContext> accountCaptor = ArgumentCaptor.forClass(AcmeAccountContext.class);
        verify(acmeClient).renewCertificate(accountCaptor.capture(), eq(HOSTNAMES), any(), any());
        assertThat(accountCaptor.getValue().contacts()).containsExactly("dstls@example.org");
    }

    @Test
    void getNextRenewalTimeShouldDelegateToTheSharedEngine() {
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo("Test CA", "http://testca:8887");
        X509Certificate certificate = mock(X509Certificate.class);
        Instant expected = Instant.now().plusSeconds(3600);
        when(acmeClient.getNextRenewalTime(any(AcmeAccountContext.class), any())).thenReturn(expected);

        Instant result = service().getNextRenewalTime(caInfo, certificate);

        assertThat(result).isEqualTo(expected);
        ArgumentCaptor<AcmeAccountContext> accountCaptor = ArgumentCaptor.forClass(AcmeAccountContext.class);
        verify(acmeClient).getNextRenewalTime(accountCaptor.capture(), eq(certificate));
        assertThat(accountCaptor.getValue().accountAlias()).isEqualTo(EAB_ALIAS);
        assertThat(accountCaptor.getValue().caName()).isEqualTo("Test CA");
    }

    private static ApprovedConnectorTlsCAInfo connectorTlsCaInfo(String name, String acmeServerDirectoryUrl) {
        return new ApprovedConnectorTlsCAInfo(name, null, List.of(), acmeServerDirectoryUrl, null, null);
    }
}
