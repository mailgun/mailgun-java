package com.mailgun.exception;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeMap;

/**
 * A request failure reported by a Mailgun SDK client.
 */
public final class MailgunApiException extends MailGunException {

    private final int statusCode;
    private final Map<String, List<String>> responseHeaders;
    private final String responseBody;

    public MailgunApiException(int statusCode, Map<String, ? extends Collection<String>> responseHeaders,
                               String responseBody, Throwable cause) {
        super(statusCode > 0 ? "Mailgun request failed (HTTP " + statusCode + ")" : "Mailgun request failed", cause);
        this.statusCode = statusCode;
        Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        responseHeaders.forEach((name, values) -> headers.put(name, List.copyOf(values)));
        this.responseHeaders = Collections.unmodifiableMap(headers);
        this.responseBody = responseBody;
    }

    /**
     * Returns the HTTP status when available, or an empty value when no response was received.
     *
     * @return HTTP status
     */
    public OptionalInt getStatusCode() {
        return statusCode > 0 ? OptionalInt.of(statusCode) : OptionalInt.empty();
    }

    /**
     * Returns an immutable, case-insensitive view of the response headers.
     *
     * @return headers
     */
    public Map<String, List<String>> getResponseHeaders() {
        return responseHeaders;
    }

    /**
     * Returns the available response body as UTF-8 text.
     *
     * @return response text
     */
    public Optional<String> getResponseBody() {
        return Optional.ofNullable(responseBody);
    }
}
