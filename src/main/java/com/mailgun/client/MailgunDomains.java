package com.mailgun.client;

import com.mailgun.api.v4.MailgunDomainsApi;
import com.mailgun.enums.YesNo;
import com.mailgun.enums.YesNoHtml;
import com.mailgun.exception.MailgunApiException;
import com.mailgun.model.ResponseWithMessage;
import com.mailgun.model.credentials.SmtpCredentialCreateRequest;
import com.mailgun.model.credentials.SmtpCredentialDeleteResponse;
import com.mailgun.model.credentials.SmtpCredentialOperationResponse;
import com.mailgun.model.credentials.SmtpCredentialUpdateRequest;
import com.mailgun.model.credentials.SmtpCredentialsDeleteResponse;
import com.mailgun.model.credentials.SmtpCredentialsListQuery;
import com.mailgun.model.credentials.SmtpCredentialsListResponse;
import com.mailgun.model.domainkeys.DkimAuthorityRequest;
import com.mailgun.model.domainkeys.DkimAuthorityResponse;
import com.mailgun.model.domainkeys.DkimSelectorRequest;
import com.mailgun.model.domains.DomainConnectionRequest;
import com.mailgun.model.domains.DomainConnectionResponse;
import com.mailgun.model.domains.DomainCredentials;
import com.mailgun.model.domains.DomainListResponse;
import com.mailgun.model.domains.DomainRequest;
import com.mailgun.model.domains.DomainResponse;
import com.mailgun.model.domains.DomainTrackingResponse;
import com.mailgun.model.domains.DomainUnsubscribeConnectionSettingsRequest;
import com.mailgun.model.domains.DomainUpdateRequest;
import com.mailgun.model.domains.DomainsParametersFilter;
import com.mailgun.model.domains.OpenTrackingSettingsRequest;
import com.mailgun.model.domains.SingleDomainResponse;
import com.mailgun.model.domains.UpdateDomainClickTrackingSettingsResponse;
import com.mailgun.model.domains.UpdateDomainConnectionResponse;
import com.mailgun.model.domains.UpdateDomainOpenTrackingSettingsResponse;
import com.mailgun.model.domains.UpdateDomainUnsubscribeTrackingSettingsResponse;

import static com.mailgun.client.MailgunRequestExecutor.execute;

/**
 * Synchronous domain management using v4 for domain queries, creation, updates and verification,
 * and v3 for deletion, SMTP credentials, connection settings, tracking and DKIM.
 * Request failures are reported as {@link MailgunApiException}.
 */
public final class MailgunDomains {

    private final MailgunDomainsApi v4;
    private final com.mailgun.api.v3.MailgunDomainsApi v3;

    MailgunDomains(MailgunDomainsApi v4, com.mailgun.api.v3.MailgunDomainsApi v3) {
        this.v4 = v4;
        this.v3 = v3;
    }

    public DomainListResponse getDomainsList() {
        return execute(v4::getDomainsList);
    }

    public DomainListResponse getDomainsList(DomainsParametersFilter filter) {
        return execute(() -> v4.getDomainsList(filter));
    }

    public DomainResponse createNewDomain(DomainRequest request) {
        return execute(() -> v4.createNewDomain(request));
    }

    public SingleDomainResponse getSingleDomain(String domain) {
        return execute(() -> v4.getSingleDomain(domain));
    }

    public DomainResponse updateDomain(String domain, DomainUpdateRequest request) {
        return execute(() -> v4.updateDomain(domain, request));
    }

    public DomainResponse verifyDomain(String domain) {
        return execute(() -> v4.verifyDomain(domain));
    }

    public ResponseWithMessage deleteDomain(String domain) {
        return execute(() -> v3.deleteDomain(domain));
    }

    public SmtpCredentialsListResponse getCredentials(String domain) {
        return execute(() -> v3.getCredentials(domain));
    }

    public SmtpCredentialsListResponse getCredentials(String domain, SmtpCredentialsListQuery query) {
        return execute(() -> v3.getCredentials(domain, query));
    }

    public SmtpCredentialOperationResponse createCredentials(String domain, SmtpCredentialCreateRequest request) {
        return execute(() -> v3.createCredentials(domain, request));
    }

    public ResponseWithMessage createNewCredentials(String domain, DomainCredentials request) {
        return execute(() -> v3.createNewCredentials(domain, request));
    }

    public SmtpCredentialsDeleteResponse deleteAllCredentials(String domain) {
        return execute(() -> v3.deleteAllCredentials(domain));
    }

    public SmtpCredentialOperationResponse updateCredentials(
            String domain, String spec, SmtpCredentialUpdateRequest request) {
        return execute(() -> v3.updateCredentials(domain, spec, request));
    }

    public ResponseWithMessage updateCredentials(String domain, String login, String password) {
        return execute(() -> v3.updateCredentials(domain, login, password));
    }

    public ResponseWithMessage deleteCredentials(String domain, String login) {
        return execute(() -> v3.deleteCredentials(domain, login));
    }

    public SmtpCredentialDeleteResponse deleteCredential(String domain, String spec) {
        return execute(() -> v3.deleteCredential(domain, spec));
    }

    public DomainConnectionResponse getDomainConnectionSettings(String domain) {
        return execute(() -> v3.getDomainConnectionSettings(domain));
    }

    public UpdateDomainConnectionResponse updateDomainConnectionSettings(
            String domain, DomainConnectionRequest request) {
        return execute(() -> v3.updateDomainConnectionSettings(domain, request));
    }

    public DomainTrackingResponse getDomainTrackingSettings(String domain) {
        return execute(() -> v3.getDomainTrackingSettings(domain));
    }

    public UpdateDomainOpenTrackingSettingsResponse updateDomainOpenTrackingSettings(
            String domain, OpenTrackingSettingsRequest request) {
        return execute(() -> v3.updateDomainOpenTrackingSettings(domain, request));
    }

    public UpdateDomainOpenTrackingSettingsResponse updateDomainOpenTrackingSettings(String domain, YesNo active) {
        return execute(() -> v3.updateDomainOpenTrackingSettings(domain, active));
    }

    public UpdateDomainClickTrackingSettingsResponse updateDomainClickTrackingSettings(
            String domain, YesNoHtml active) {
        return execute(() -> v3.updateDomainClickTrackingSettings(domain, active));
    }

    public UpdateDomainUnsubscribeTrackingSettingsResponse updateDomainUnsubscribeConnectionSettings(
            String domain, DomainUnsubscribeConnectionSettingsRequest request) {
        return execute(() -> v3.updateDomainUnsubscribeConnectionSettings(domain, request));
    }

    public DkimAuthorityResponse updateDkimAuthority(String domain, DkimAuthorityRequest request) {
        return execute(() -> v3.updateDkimAuthority(domain, request));
    }

    public ResponseWithMessage updateDkimSelector(String domain, DkimSelectorRequest request) {
        return execute(() -> v3.updateDkimSelector(domain, request));
    }
}
