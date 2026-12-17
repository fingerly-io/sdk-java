package io.fingerly.server;

/**
 * Which limit refused a request: {@link FingerlyApiException#getRateLimitScope()}, and the {@code
 * scope} of an {@code identification.refused} webhook for {@code rate_limited}.
 */
public final class RateLimitScope {

    private RateLimitScope() {}

    /** The key's own limit. */
    public static final String KEY = "key";

    /** The organization's limit. */
    public static final String ORGANIZATION = "organization";

    /** The organization's limit on staging and development traffic together. */
    public static final String ORGANIZATION_NONPRODUCTION = "organization_nonproduction";

    /** The share of the organization's limit that is kept for production. */
    public static final String ORGANIZATION_RESERVE = "organization_reserve";

    /** The project's share of the organization's limit. */
    public static final String PROJECT_SHARE = "project_share";

    /** One visitor address sending too fast with a public key. */
    public static final String ADDRESS = "address";

    /** The organization's daily allowance, renewed at the next UTC day. Only agent sightings have one. */
    public static final String DAILY = "daily";
}
