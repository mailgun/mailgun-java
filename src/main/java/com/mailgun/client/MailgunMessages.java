package com.mailgun.client;

import com.mailgun.api.v3.MailgunMessagesApi;
import com.mailgun.exception.MailgunApiException;
import com.mailgun.model.ResponseWithMessage;
import com.mailgun.model.message.MailgunMimeMessage;
import com.mailgun.model.message.Message;
import com.mailgun.model.message.MessageResponse;
import com.mailgun.model.message.SendingQueuesResponse;
import com.mailgun.model.message.StoreMessageResponse;

import static com.mailgun.client.MailgunRequestExecutor.execute;

/**
 * Synchronous operations for the Mailgun Messages API. Request failures use
 * {@link MailgunApiException} with any available HTTP error details.
 */
public final class MailgunMessages {

    private final MailgunMessagesApi api;

    MailgunMessages(MailgunMessagesApi api) {
        this.api = api;
    }

    public StoreMessageResponse getStoredMessage(String domain, String storageKey) {
        return execute(() -> api.getStoredMessage(domain, storageKey));
    }

    public MessageResponse sendMessage(String domain, Message message) {
        return execute(() -> api.sendMessage(domain, message));
    }

    public MessageResponse sendMIMEMessage(String domain, MailgunMimeMessage message) {
        return execute(() -> api.sendMIMEMessage(domain, message));
    }

    public SendingQueuesResponse getSendingQueues(String domain) {
        return execute(() -> api.getSendingQueues(domain));
    }

    public ResponseWithMessage deleteEnvelopes(String domain) {
        return execute(() -> api.deleteEnvelopes(domain));
    }
}
