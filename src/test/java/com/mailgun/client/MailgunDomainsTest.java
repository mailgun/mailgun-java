package com.mailgun.client;

import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.mailgun.api.WireMockBaseTest;
import com.mailgun.enums.YesNo;
import com.mailgun.enums.YesNoHtml;
import com.mailgun.exception.MailgunApiException;
import com.mailgun.model.domainkeys.DkimAuthorityRequest;
import com.mailgun.model.domainkeys.DkimSelectorRequest;
import com.mailgun.model.domains.DomainConnectionRequest;
import com.mailgun.model.domains.DomainRequest;
import com.mailgun.model.domains.DomainUnsubscribeConnectionSettingsRequest;
import com.mailgun.model.domains.OpenTrackingSettingsRequest;
import com.mailgun.utils.TestHeadersUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.mailgun.constants.TestConstants.TEST_API_KEY;
import static com.mailgun.constants.TestConstants.TEST_DOMAIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MailgunDomainsTest extends WireMockBaseTest {

    private static final String DOMAIN_PATH = "/v3/domains/" + TEST_DOMAIN;
    private static final String DOMAIN_JSON = "{\"domain\":{\"name\":\"" + TEST_DOMAIN + "\"}}";
    private MailgunDomains domains;

    @BeforeEach
    void setUp() {
        domains = MailgunClient.config(wireMockServer.baseUrl(), TEST_API_KEY).createDomains();
    }

    @Test
    void createDomain() {
        stubSuccess(form(post(urlEqualTo("/v4/domains")), "name", TEST_DOMAIN), DOMAIN_JSON);
        DomainRequest request = DomainRequest.builder().name(TEST_DOMAIN).build();
        assertEquals(TEST_DOMAIN, domains.createNewDomain(request).getDomain().getName());
    }

    @Test
    void verifyDomain() {
        stubSuccess(put(urlEqualTo("/v4/domains/" + TEST_DOMAIN + "/verify")), DOMAIN_JSON);
        assertEquals(TEST_DOMAIN, domains.verifyDomain(TEST_DOMAIN).getDomain().getName());
    }

    @Test
    void deleteDomain() {
        stubSuccess(delete(urlEqualTo(DOMAIN_PATH)), "{\"message\":\"Deleted\"}");
        assertEquals("Deleted", domains.deleteDomain(TEST_DOMAIN).getMessage());
    }

    @Test
    void connectionSettings() {
        stubSuccess(get(urlEqualTo(DOMAIN_PATH + "/connection")), "{\"connection\":{\"require_tls\":false}}");
        stubUpdate("/connection", "require_tls", "true", "{\"require_tls\":true}");
        DomainConnectionRequest request = DomainConnectionRequest.builder().requireTls(true).build();

        assertEquals(false, domains.getDomainConnectionSettings(TEST_DOMAIN).getConnection().getRequireTls());
        assertTrue(domains.updateDomainConnectionSettings(TEST_DOMAIN, request).getRequireTls());
    }

    @Test
    void trackingSettings() {
        stubSuccess(get(urlEqualTo(DOMAIN_PATH + "/tracking")), "{\"tracking\":{\"open\":{\"active\":true}}}");
        assertTrue(domains.getDomainTrackingSettings(TEST_DOMAIN).getTracking().getOpen().getActive());
    }

    @Test
    void openTracking() {
        stubUpdate("/tracking/open", "place_at_the_top", "true", "{\"open\":{\"place_at_the_top\":true}}");
        stubUpdate("/tracking/open", "active", "no", "{\"open\":{\"active\":false}}");
        OpenTrackingSettingsRequest request = OpenTrackingSettingsRequest.builder().placeAtTheTop(true).build();

        assertTrue(domains.updateDomainOpenTrackingSettings(TEST_DOMAIN, request).getOpen().getPlaceAtTheTop());
        assertEquals(false, domains.updateDomainOpenTrackingSettings(TEST_DOMAIN, YesNo.NO).getOpen().getActive());
    }

    @Test
    void clickTracking() {
        stubUpdate("/tracking/click", "active", "htmlonly", "{\"click\":{\"active\":\"htmlonly\"}}");
        assertEquals(YesNoHtml.HTML_ONLY,
                domains.updateDomainClickTrackingSettings(TEST_DOMAIN, YesNoHtml.HTML_ONLY).getClick().getActive());
    }

    @Test
    void unsubscribeTracking() {
        stubUpdate("/tracking/unsubscribe", "text_footer", "Footer", "{\"unsubscribe\":{\"text_footer\":\"Footer\"}}");
        DomainUnsubscribeConnectionSettingsRequest request = DomainUnsubscribeConnectionSettingsRequest.builder()
                .textFooter("Footer").build();
        assertEquals("Footer", domains.updateDomainUnsubscribeConnectionSettings(TEST_DOMAIN, request)
                .getUnsubscribe().getTextFooter());
    }

    @Test
    void dkimAuthority() {
        stubUpdate("/dkim_authority", "self", "true", "{\"changed\":true}");
        DkimAuthorityRequest request = DkimAuthorityRequest.builder().self(true).build();
        assertTrue(domains.updateDkimAuthority(TEST_DOMAIN, request).getChanged());
    }

    @Test
    void dkimSelector() {
        stubUpdate("/dkim_selector", "dkim_selector", "key1", "{\"message\":\"Updated\"}");
        DkimSelectorRequest request = DkimSelectorRequest.builder().dkimSelector("key1").build();
        assertEquals("Updated", domains.updateDkimSelector(TEST_DOMAIN, request).getMessage());
    }

    @Test
    void reportsDomainErrorDetails() {
        stubFor(get(urlEqualTo("/v4/domains/missing.example"))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .willReturn(aResponse().withStatus(404).withBody("Domain not found")));
        MailgunApiException error = assertThrows(MailgunApiException.class,
                () -> domains.getSingleDomain("missing.example"));
        assertEquals(404, error.getStatusCode().orElseThrow());
        assertEquals("Domain not found", error.getResponseBody().orElseThrow());
    }

    private void stubUpdate(String path, String field, String value, String body) {
        stubSuccess(form(put(urlEqualTo(DOMAIN_PATH + path)), field, value), body);
    }

    private MappingBuilder form(MappingBuilder request, String field, String value) {
        return request.withHeader("Content-Type", containing("multipart/form-data"))
                .withRequestBody(containing("name=\"" + field + "\""))
                .withRequestBody(containing("\r\n\r\n" + value + "\r\n"));
    }

    private void stubSuccess(MappingBuilder request, String body) {
        stubFor(request.withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody(body)));
    }
}
