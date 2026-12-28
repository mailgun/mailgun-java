package com.mailgun.client;

import com.mailgun.api.v3.MailgunEventsApi;
import com.mailgun.exception.MailgunApiException;
import com.mailgun.model.events.EventsQueryOptions;
import com.mailgun.model.events.EventsResponse;

import static com.mailgun.client.MailgunRequestExecutor.execute;

/**
 * Synchronous Events operations. Request failures are reported as
 * {@link MailgunApiException} with any available HTTP error details.
 */
public final class MailgunEvents {

    private final MailgunEventsApi api;

    MailgunEvents(MailgunEventsApi api) {
        this.api = api;
    }

    /** Retrieves one page of events without filters. */
    public EventsResponse getAllEvents(String domain) {
        return execute(() -> api.getAllEvents(domain));
    }

    /** Retrieves one page of events matching the supplied filters. */
    public EventsResponse getEvents(String domain, EventsQueryOptions queryOptions) {
        return execute(() -> api.getEvents(domain, queryOptions));
    }

    /** Retrieves a page using the ID following {@code /events/} in a paging URL. */
    public EventsResponse getEvents(String domain, String pageId) {
        return execute(() -> api.getEvents(domain, pageId));
    }
}
