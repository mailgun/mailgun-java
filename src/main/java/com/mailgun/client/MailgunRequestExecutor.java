package com.mailgun.client;

import com.mailgun.exception.MailgunApiException;
import feign.FeignException;
import feign.RetryableException;

import java.util.function.Supplier;

final class MailgunRequestExecutor {

    private MailgunRequestExecutor() {
    }

    static <T> T execute(Supplier<T> request) {
        try {
            return request.get();
        } catch (FeignException e) {
            // Feign stores the HTTP response details in the cause for Retry-After errors.
            FeignException responseError = e instanceof RetryableException && e.getCause() instanceof FeignException
                    ? (FeignException) e.getCause()
                    : e;
            String body = responseError.responseBody().isPresent() ? responseError.contentUTF8() : null;
            throw new MailgunApiException(e.status(), responseError.responseHeaders(), body, responseError.getCause());
        }
    }
}
