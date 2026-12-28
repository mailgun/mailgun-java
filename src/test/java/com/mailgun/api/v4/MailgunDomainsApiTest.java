package com.mailgun.api.v4;

import com.mailgun.api.WireMockBaseTest;
import com.mailgun.client.MailgunClient;
import com.mailgun.client.MailgunDomains;
import com.mailgun.model.domains.Domain;
import com.mailgun.model.domains.DomainListResponse;
import com.mailgun.model.domains.DomainResponse;
import com.mailgun.enums.DomainState;
import com.mailgun.model.domains.DomainUpdateRequest;
import com.mailgun.model.domains.DomainsParametersFilter;
import com.mailgun.model.domains.SingleDomainResponse;
import com.mailgun.utils.TestHeadersUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.mailgun.constants.TestConstants.TEST_API_KEY;
import static com.mailgun.constants.TestConstants.TEST_DOMAIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MailgunDomainsApiTest extends WireMockBaseTest {

    private MailgunDomainsApi mailgunDomainsApi;
    private MailgunDomains domains;

    @BeforeEach
    void setUp() {
        MailgunClient.MailgunClientBuilder builder = MailgunClient.config(wireMockServer.baseUrl(), TEST_API_KEY);
        mailgunDomainsApi = builder.createApi(MailgunDomainsApi.class);
        domains = builder.createDomains();
    }

    @Test
    void getDomainsListSuccessTest() {
        String body = "{\"total_count\":1,\"items\":[{\"id\":\"id1\",\"name\":\"example.com\",\"state\":\"active\",\"type\":\"custom\"}]}";
        stubFor(get(urlEqualTo("/v4/domains"))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .withHeader("Accept", equalTo("application/json"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));

        DomainListResponse result = mailgunDomainsApi.getDomainsList();
        assertEquals(result, domains.getDomainsList());

        assertNotNull(result);
        assertEquals(1, result.getTotalCount());
        assertEquals(1, result.getItems().size());
        Domain domain = result.getItems().get(0);
        assertEquals("id1", domain.getId());
        assertEquals("example.com", domain.getName());
        assertEquals(DomainState.ACTIVE, domain.getState());
    }

    @Test
    void getDomainsListWithFilterSuccessTest() {
        String body = "{\"total_count\":0,\"items\":[]}";
        stubFor(get(urlPathEqualTo("/v4/domains"))
                .withQueryParam("state", equalTo("active"))
                .withQueryParam("limit", equalTo("100"))
                .withQueryParam("search", equalTo("test"))
                .withQueryParam("include_subaccounts", equalTo("true"))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));

        DomainsParametersFilter filter = DomainsParametersFilter.builder()
                .state(DomainState.ACTIVE)
                .limit(100)
                .search("test")
                .includeSubaccounts(true)
                .build();
        DomainListResponse result = mailgunDomainsApi.getDomainsList(filter);
        assertEquals(result, domains.getDomainsList(filter));

        assertNotNull(result);
        assertEquals(0, result.getTotalCount());
    }

    @Test
    void getSingleDomainSuccessTest() {
        String body = "{\"domain\":{\"id\":\"id1\",\"name\":\"example.com\",\"state\":\"active\"},\"receiving_dns_records\":[],\"sending_dns_records\":[]}";
        stubFor(get(urlPathEqualTo("/" + MailgunDomainsApi.getApiVersion().getValue() + "/domains/" + TEST_DOMAIN))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));

        SingleDomainResponse result = mailgunDomainsApi.getSingleDomain(TEST_DOMAIN);
        assertEquals(result, domains.getSingleDomain(TEST_DOMAIN));

        assertNotNull(result);
        assertNotNull(result.getDomain());
        assertEquals("example.com", result.getDomain().getName());
    }

    @Test
    void updateDomainSuccessTest() {
        String body = "{\"message\":\"Domain updated\",\"domain\":{\"name\":\"" + TEST_DOMAIN + "\"},\"receiving_dns_records\":[],\"sending_dns_records\":[]}";
        stubFor(put(urlEqualTo("/v4/domains/" + TEST_DOMAIN))
                .withHeader("Content-Type", containing("multipart/form-data"))
                .withRequestBody(containing("name=\"require_tls\""))
                .withRequestBody(containing("name=\"web_scheme\""))
                .withRequestBody(containing("https"))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));

        DomainUpdateRequest request = DomainUpdateRequest.builder()
                .requireTls(true)
                .webScheme(com.mailgun.enums.WebScheme.HTTPS)
                .build();
        DomainResponse result = mailgunDomainsApi.updateDomain(TEST_DOMAIN, request);
        assertEquals(result, domains.updateDomain(TEST_DOMAIN, request));

        assertNotNull(result);
        assertEquals("Domain updated", result.getMessage());
        assertNotNull(result.getDomain());
        assertEquals(TEST_DOMAIN, result.getDomain().getName());
    }
}
