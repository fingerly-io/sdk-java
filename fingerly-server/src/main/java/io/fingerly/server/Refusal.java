package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/** The data of an {@code identification.refused} webhook: which request was refused, and why. */
public final class Refusal {

    @JsonProperty("request_id")
    private String requestId;

    @JsonProperty("sdk_key_id")
    private String sdkKeyId;

    @JsonProperty("project_id")
    private String projectId;

    @JsonProperty("reason")
    private String reason;

    @JsonProperty("status")
    private int status;

    @JsonProperty("retry_after_seconds")
    private Integer retryAfterSeconds;

    @JsonProperty("scope")
    private String scope;

    @JsonProperty("suppressed")
    private int suppressed;

    Refusal() {}

    static void check(Shape shape) {
        shape.text("request_id")
                .text("sdk_key_id")
                .nullableText("project_id")
                .text("reason")
                .integer("status")
                .nullableInteger("retry_after_seconds")
                .nullableText("scope")
                .integer("suppressed");
    }

    /** Identifies the refused request. */
    public String getRequestId() {
        return requestId;
    }

    /** The SDK key the request was sent with. */
    public String getSdkKeyId() {
        return sdkKeyId;
    }

    /** The key's project. Empty when the request named no key that exists. */
    public Optional<String> getProjectId() {
        return Optional.ofNullable(projectId);
    }

    /** Why the request was refused. See {@link RefusalReason}. */
    public String getReason() {
        return reason;
    }

    /** The HTTP status the request was answered with. */
    public int getStatus() {
        return status;
    }

    /** When a rate refusal can be retried, in seconds. Empty for any other reason. */
    public Optional<Integer> getRetryAfterSeconds() {
        return Optional.ofNullable(retryAfterSeconds);
    }

    /** Which limit refused the request. See {@link RateLimitScope}. Empty when none applies. */
    public Optional<String> getScope() {
        return Optional.ofNullable(scope);
    }

    /**
     * How many refusals of the same reason were folded into this one since
     * the last one sent.
     */
    public int getSuppressed() {
        return suppressed;
    }

    @Override
    public String toString() {
        return "Refusal[requestId=" + requestId + ", reason=" + reason + ", status=" + status + "]";
    }
}
