package com.mailgun.client;

import com.mailgun.api.v3.MailgunStoreMessagesApi;
import com.mailgun.exception.MailgunApiException;
import com.mailgun.model.message.MessageResponse;
import com.mailgun.model.message.StoreMessageResponse;

import static com.mailgun.client.MailgunRequestExecutor.execute;

/**
 * Synchronous operations on a single stored message.
 * Request failures are reported as {@link MailgunApiException}.
 */
public final class MailgunStoredMessages {

    private final MailgunStoreMessagesApi api;

    MailgunStoredMessages(MailgunStoreMessagesApi api) {
        this.api = api;
    }

    public StoreMessageResponse retrieveMessage() {
        return execute(api::retrieveMessage);
    }

    public MessageResponse resendMessage(String recipientEmail) {
        return execute(() -> api.resendMessage(recipientEmail));
    }
}
