package com.mailgun.client;

import com.mailgun.api.v3.MailgunIpWarmupsApi;
import com.mailgun.exception.MailgunApiException;
import com.mailgun.model.ResponseWithMessage;
import com.mailgun.model.ipwarmups.IpWarmupDetailsResponse;
import com.mailgun.model.ipwarmups.IpWarmupsListQuery;
import com.mailgun.model.ipwarmups.IpWarmupsListResponse;

import static com.mailgun.client.MailgunRequestExecutor.execute;

/**
 * Synchronous IP warmup operations. Request failures are reported as
 * {@link MailgunApiException} with any available HTTP error details.
 */
public final class MailgunIpWarmups {

    private final MailgunIpWarmupsApi api;

    MailgunIpWarmups(MailgunIpWarmupsApi api) {
        this.api = api;
    }

    public IpWarmupsListResponse listIpWarmups() {
        return execute(api::listIpWarmups);
    }

    public IpWarmupsListResponse listIpWarmups(IpWarmupsListQuery query) {
        return execute(() -> api.listIpWarmups(query));
    }

    public IpWarmupDetailsResponse getIpWarmup(String address) {
        return execute(() -> api.getIpWarmup(address));
    }

    public ResponseWithMessage createIpWarmup(String address) {
        return execute(() -> api.createIpWarmup(address));
    }

    public ResponseWithMessage cancelIpWarmup(String address) {
        return execute(() -> api.cancelIpWarmup(address));
    }
}
