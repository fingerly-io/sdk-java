package io.fingerly.server;

/**
 * The {@link Check#getResult()} values, as the exact strings the API sends.
 *
 * <pre>{@code
 * boolean onVpn = event.getChecks()
 *         .flatMap(Checks::getVpn)
 *         .map(vpn -> CheckResult.FOUND.equals(vpn.getResult()))
 *         .orElse(false);
 * }</pre>
 */
public final class CheckResult {

    private CheckResult() {}

    /** The group was found on this event. {@link Check#getConfidence()} says how sure. */
    public static final String FOUND = "found";

    /**
     * The group was checked and not found. That is not proof it is absent, and
     * {@link Check#isPartial()} is true when some of its checks could not run.
     */
    public static final String NOT_FOUND = "not_found";

    /** The group was not checked on this event. {@link Check#getReason()} says why. */
    public static final String NOT_CHECKED = "not_checked";
}
