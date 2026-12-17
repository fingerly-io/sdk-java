package io.fingerly.server;

/**
 * Which risk profile scored an event: the {@code source} of an archived document's {@code risk}.
 */
public final class RiskSource {

    private RiskSource() {}

    /** The SDK key's own profile. */
    public static final String KEY = "key";

    /** The organization's profile. */
    public static final String ORGANIZATION = "organization";

    /** The weights the platform ships with. */
    public static final String DEFAULT = "default";
}
