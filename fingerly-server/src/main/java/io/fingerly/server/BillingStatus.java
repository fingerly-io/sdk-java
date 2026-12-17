package io.fingerly.server;

/**
 * An organization's billing status: {@code previous_status} and {@code current_status} of a
 * {@code billing.status_changed} webhook.
 */
public final class BillingStatus {

    private BillingStatus() {}

    /** No payment method on file. Traffic is paid from credit. */
    public static final String FREE = "free";

    /** A payment method is on file. */
    public static final String ACTIVE = "active";

    /** A payment failed. Traffic is still accepted. */
    public static final String PAST_DUE = "past_due";

    /** Identify requests are refused. */
    public static final String BLOCKED = "blocked";
}
