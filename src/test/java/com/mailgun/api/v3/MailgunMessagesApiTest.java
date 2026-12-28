package com.mailgun.api.v3;

import com.github.tomakehurst.wiremock.http.Fault;
import com.mailgun.api.MailgunApi;
import com.mailgun.api.WireMockBaseTest;
import com.mailgun.client.MailgunClient;
import com.mailgun.client.MailgunMessages;
import com.mailgun.client.MailgunStoredMessages;
import com.mailgun.exception.MailgunApiException;
import com.mailgun.model.ResponseWithMessage;
import com.mailgun.model.message.MailgunMimeMessage;
import com.mailgun.model.message.Message;
import com.mailgun.model.message.MessageResponse;
import com.mailgun.model.message.SendingQueueDisabled;
import com.mailgun.model.message.SendingQueueInfo;
import com.mailgun.model.message.SendingQueuesResponse;
import com.mailgun.model.message.StoreMessageResponse;
import com.mailgun.utils.MessageUtils;
import com.mailgun.utils.TestHeadersUtils;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.exactly;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static com.mailgun.constants.TestConstants.EMAIL_RESPONSE_ID;
import static com.mailgun.constants.TestConstants.EMAIL_RESPONSE_MESSAGE;
import static com.mailgun.constants.TestConstants.TEST_API_KEY;
import static com.mailgun.constants.TestConstants.TEST_DOMAIN;
import static com.mailgun.constants.TestConstants.TEST_EMAIL_1;
import static com.mailgun.constants.TestConstants.TEST_EMAIL_2;
import static com.mailgun.constants.TestConstants.TEST_EMAIL_SUBJECT;
import static com.mailgun.constants.TestConstants.TEST_EMAIL_TEXT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MailgunMessagesApiTest extends WireMockBaseTest {

    private MailgunMessagesApi mailgunMessagesApi;
    private MailgunMessages messages;

    @BeforeEach
    void setUp() {
        MailgunClient.MailgunClientBuilder builder = MailgunClient.config(wireMockServer.baseUrl(), TEST_API_KEY);
        mailgunMessagesApi = builder.createApi(MailgunMessagesApi.class);
        messages = builder.createMessages();
    }

    @Test
    void sendMessageWithDomainSuccessTest() {
        stubFor(post(urlPathEqualTo("/" + MailgunApi.getApiVersion().getValue() + "/" + TEST_DOMAIN + "/messages"))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .withHeader("Content-Type",
                        containing("multipart/form-data"))
                .withHeader("Accept",
                        equalTo("application/json"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(MessageUtils.getMessageResponseJsonString())));

        Message message = Message.builder()
                .from(TEST_EMAIL_1)
                .to(TEST_EMAIL_2)
                .subject(TEST_EMAIL_SUBJECT)
                .text(TEST_EMAIL_TEXT)
                .build();

        MessageResponse result = mailgunMessagesApi.sendMessage(TEST_DOMAIN, message);

        assertEquals(EMAIL_RESPONSE_ID, result.getId());
        assertEquals(EMAIL_RESPONSE_MESSAGE, result.getMessage());
        assertEquals(result, messages.sendMessage(TEST_DOMAIN, message));
    }

    @Test
    void sdkClientSendsMimeMessage() {
        stubFor(post(urlPathEqualTo("/v3/" + TEST_DOMAIN + "/messages.mime"))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .withHeader("Content-Type", containing("multipart/form-data"))
                .withRequestBody(containing("filename=\"mime-message.txt\""))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(MessageUtils.getMessageResponseJsonString())));

        MailgunMimeMessage message = MailgunMimeMessage.builder()
                .to(TEST_EMAIL_2)
                .message(new File("src/test/resources/mime-message.txt"))
                .build();

        assertEquals(EMAIL_RESPONSE_ID, messages.sendMIMEMessage(TEST_DOMAIN, message).getId());
    }

    @Test
    void sdkClientPreservesHttpErrorDetailsAfterConfiguredRetry() {
        String path = "/v3/domains/" + TEST_DOMAIN + "/sending_queues";
        String body = "{\"message\":\"Rate limit exceeded\"}";
        stubFor(get(urlPathEqualTo(path))
                .willReturn(aResponse().withStatus(429)
                        .withHeader("Retry-After", "0")
                        .withHeader("X-Request-Id", "request-123")
                        .withBody(body)));
        MailgunMessages retryingMessages = MailgunClient.config(wireMockServer.baseUrl(), TEST_API_KEY)
                .retryPolicy(0, 0, 2)
                .createMessages();

        MailgunApiException error = assertThrows(MailgunApiException.class,
                () -> retryingMessages.getSendingQueues(TEST_DOMAIN));

        verify(exactly(2), getRequestedFor(urlPathEqualTo(path)));
        assertEquals(429, error.getStatusCode().orElseThrow());
        assertEquals(List.of("request-123"), error.getResponseHeaders().get("X-REQUEST-ID"));
        assertEquals(body, error.getResponseBody().orElseThrow());
        assertEquals("Mailgun request failed (HTTP 429)", error.getMessage());
        assertThrows(UnsupportedOperationException.class, () -> error.getResponseHeaders().clear());
        assertThrows(UnsupportedOperationException.class, () -> error.getResponseHeaders().get("x-request-id").clear());
    }

    @Test
    void existingClientStillExposesFeignErrors() {
        stubFor(get(urlPathEqualTo("/v3/domains/" + TEST_DOMAIN + "/sending_queues"))
                .willReturn(aResponse().withStatus(404)));

        assertThrows(FeignException.NotFound.class, () -> mailgunMessagesApi.getSendingQueues(TEST_DOMAIN));
        MailgunApiException error = assertThrows(MailgunApiException.class,
                () -> messages.getSendingQueues(TEST_DOMAIN));
        assertEquals(404, error.getStatusCode().orElseThrow());
    }

    @Test
    void sdkClientReportsConnectionFailureWithoutHttpStatus() {
        stubFor(get(urlPathEqualTo("/v3/domains/" + TEST_DOMAIN + "/sending_queues"))
                .willReturn(aResponse().withFault(Fault.EMPTY_RESPONSE)));
        MailgunMessages singleAttemptMessages = MailgunClient.config(wireMockServer.baseUrl(), TEST_API_KEY)
                .retryPolicy(0, 0, 1)
                .createMessages();

        MailgunApiException error = assertThrows(MailgunApiException.class,
                () -> singleAttemptMessages.getSendingQueues(TEST_DOMAIN));

        assertFalse(error.getStatusCode().isPresent());
        assertTrue(error.getResponseHeaders().isEmpty());
        assertTrue(error.getResponseBody().isEmpty());
        assertNotNull(error.getCause());
    }

    @Test
    void getSendingQueuesSuccessTest() {
        String body = "{\"regular\":{\"is_disabled\":false},\"scheduled\":{\"is_disabled\":true,\"disabled\":{\"until\":\"Fri, 14 Oct 2011 12:00:00 +0000\",\"reason\":\"Maintenance\"}}}}";
        stubFor(get(urlPathEqualTo("/" + MailgunApi.getApiVersion().getValue() + "/domains/" + TEST_DOMAIN + "/sending_queues"))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .withHeader("Accept", equalTo("application/json"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));

        SendingQueuesResponse result = mailgunMessagesApi.getSendingQueues(TEST_DOMAIN);

        SendingQueueInfo regular = result.getRegular();
        assertEquals(Boolean.FALSE, regular.getIsDisabled());
        assertNull(regular.getDisabled());

        SendingQueueInfo scheduled = result.getScheduled();
        assertEquals(Boolean.TRUE, scheduled.getIsDisabled());
        SendingQueueDisabled disabled = scheduled.getDisabled();
        assertNotNull(disabled);
        assertEquals("Fri, 14 Oct 2011 12:00:00 +0000", disabled.getUntil());
        assertEquals("Maintenance", disabled.getReason());
        assertEquals(result, messages.getSendingQueues(TEST_DOMAIN));
    }

    @Test
    void deleteEnvelopesSuccessTest() {
        String body = "{\"message\":\"Queued messages deleted\"}";
        stubFor(delete(urlPathEqualTo("/" + MailgunApi.getApiVersion().getValue() + "/" + TEST_DOMAIN + "/envelopes"))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .withHeader("Accept", equalTo("application/json"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));

        ResponseWithMessage result = mailgunMessagesApi.deleteEnvelopes(TEST_DOMAIN);

        assertEquals("Queued messages deleted", result.getMessage());
        assertEquals(result.getMessage(), messages.deleteEnvelopes(TEST_DOMAIN).getMessage());
    }

    @Test
    void getStoredMessageSuccessTest() {
        String storageKey = "AgEFbHVtemk";
        String body = "{"
            + "\"Content-Transfer-Encoding\":\"7bit\","
            + "\"Content-Type\":\"multipart/alternative; boundary=xyz\","
            + "\"From\":\"Bob <bob@example.com>\","
            + "\"Message-Id\":\"<id@example.com>\","
            + "\"Mime-Version\":\"1.0\","
            + "\"Subject\":\"Hi\","
            + "\"To\":\"Alice <alice@example.com>\","
            + "\"X-Mailgun-Tag\":\"t1\","
            + "\"sender\":\"bob@example.com\","
            + "\"recipients\":\"alice@example.com\","
            + "\"body-html\":\"<p>x</p>\","
            + "\"body-plain\":\"x\","
            + "\"stripped-html\":\"<p>x</p>\","
            + "\"stripped-text\":\"x\","
            + "\"stripped-signature\":\"\","
            + "\"message-headers\":[[\"Subject\",\"Hi\"]],"
            + "\"X-Mailgun-Template-Name\":\"\","
            + "\"X-Mailgun-Template-Variables\":\"\""
            + "}";
        String path = "/v3/domains/" + TEST_DOMAIN + "/messages/" + storageKey;
        stubFor(get(urlPathEqualTo(path))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .withHeader("Accept", equalTo("application/json"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));

        StoreMessageResponse result = mailgunMessagesApi.getStoredMessage(TEST_DOMAIN, storageKey);

        assertEquals("7bit", result.getContentTransferEncoding());
        assertEquals("Hi", result.getSubject());
        assertEquals("<p>x</p>", result.getBodyHtml());
        assertEquals("t1", result.getXMailgunTag());
        assertEquals(result, messages.getStoredMessage(TEST_DOMAIN, storageKey));
        assertEquals(result, storedMessages(path).retrieveMessage());
    }

    @Test
    void resendStoredMessageUsesAbsoluteUrlAndMultipartRecipient() {
        String path = "/v3/domains/" + TEST_DOMAIN + "/messages/resend-key";
        stubFor(post(urlPathEqualTo(path))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .withHeader("Accept", equalTo("application/json"))
                .withHeader("Content-Type", containing("multipart/form-data"))
                .withRequestBody(containing("name=\"to\""))
                .withRequestBody(containing(TEST_EMAIL_2))
                .willReturn(aResponse().withHeader("Content-Type", "application/json")
                        .withBody(MessageUtils.getMessageResponseJsonString())));

        MessageResponse result = storedMessages(path).resendMessage(TEST_EMAIL_2);

        assertEquals(EMAIL_RESPONSE_ID, result.getId());
        assertEquals(EMAIL_RESPONSE_MESSAGE, result.getMessage());
    }

    @Test
    void storedMessageReportsHttpErrorDetails() {
        String path = "/v3/domains/" + TEST_DOMAIN + "/messages/expired";
        stubFor(get(urlPathEqualTo(path))
                .withHeader("Authorization", equalTo(TestHeadersUtils.getExpectedAuthHeader()))
                .willReturn(aResponse().withStatus(404).withBody("Message expired")));

        MailgunApiException error = assertThrows(MailgunApiException.class, storedMessages(path)::retrieveMessage);

        assertEquals(404, error.getStatusCode().orElseThrow());
        assertEquals("Message expired", error.getResponseBody().orElseThrow());
    }

    private MailgunStoredMessages storedMessages(String path) {
        return MailgunClient.config(wireMockServer.baseUrl() + path, TEST_API_KEY).createStoredMessages();
    }
}
