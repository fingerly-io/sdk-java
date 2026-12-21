package io.fingerly.server;

/**
 * The {@link EventSignalGroup#getResult()} values, as the exact strings the API sends.
 *
 * <pre>{@code
 * boolean onVpn = event.getSignals()
 *         .flatMap(EventSignals::getVpn)
 *         .map(vpn -> CheckResult.FOUND.equals(vpn.getResult()))
 *         .orElse(false);
 * }</pre>
 */
public final class CheckResult {

    private CheckResult() {}

    /** The group was found on this event. {@link EventSignalGroup#getConfidence()} says how sure,
     * and {@link EventSignalGroup#getFired()} lists the signals that counted. */
    public static final String FOUND = "found";

    /**
     * The group was checked and not found. That is not proof it is absent, and
     * {@link EventSignalGroup#isPartial()} is true when it was answered with
     * part of what it reads.
     */
    public static final String NOT_FOUND = "not_found";

    /** The group was not checked on this event. {@link EventSignalGroup#getReason()} says why. */
    public static final String NOT_CHECKED = "not_checked";
}
