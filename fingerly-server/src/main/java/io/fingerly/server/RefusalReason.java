package io.fingerly.server;

/**
 * Why identify requests were refused: the {@code reason} of an {@code identification.refused}
 * webhook.
 */
public final class RefusalReason {

    private RefusalReason() {}

    /** The key has expired. */
    public static final String EXPIRED_KEY = "expired_key";

    /** The key was revoked. */
    public static final String REVOKED_KEY = "revoked_key";

    /** The site is not among the key's allowed origins. */
    public static final String ORIGIN_NOT_ALLOWED = "origin_not_allowed";

    /** A secret key was sent from a mobile app. */
    public static final String SECRET_KEY_IN_APP = "secret_key_in_app";

    /** The production key names no app for the platform. */
    public static final String APP_NOT_CONFIGURED = "app_not_configured";

    /** The app is not among the key's allowed apps. */
    public static final String APP_NOT_ALLOWED = "app_not_allowed";

    /** The organization is suspended or closed. */
    public static final String ORGANIZATION_SUSPENDED = "organization_suspended";

    /** Billing is blocked. */
    public static final String BILLING_BLOCKED = "billing_blocked";

    /** The organization is out of credit. */
    public static final String NO_CREDIT = "no_credit";

    /** A rate limit was exceeded; {@code scope} says which. */
    public static final String RATE_LIMITED = "rate_limited";
}
