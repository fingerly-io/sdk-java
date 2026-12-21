package io.fingerly.server;

/**
 * The {@link EventSignalGroup#getReason()} values, as the exact strings the API sends.
 *
 * <p>The server may add reasons, so compare with {@code equals} or
 * {@code switch} and keep a default branch for values not listed here.
 */
public final class CheckReason {

    private CheckReason() {}

    /** The check needs earlier identifications, and none could be read for this event. */
    public static final String NO_HISTORY = "no_history";

    /** The check needs what is usual for the project, and that is still being learned. */
    public static final String LEARNING = "learning";

    /** What the check needs is not in this event. */
    public static final String NOT_IN_REPORT = "not_in_report";

    /** Fingerly does not run the check on this platform yet. */
    public static final String NOT_SUPPORTED = "not_supported";
}
