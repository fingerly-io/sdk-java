package io.fingerly.server;

/**
 * The {@link EventRisk#getLevel()} bands, as the exact strings the API sends.
 *
 * <p>The accessor stays a plain string. {@link EventObject#getRisk()} is
 * empty when the event was not scored.
 *
 * <pre>{@code
 * boolean review = event.getRisk()
 *         .map(risk -> SuspectLevel.HIGH.equals(risk.getLevel()))
 *         .orElse(false);
 * }</pre>
 */
public final class SuspectLevel {

    private SuspectLevel() {}

    /** The lowest band. */
    public static final String LOW = "low";

    /** The middle band. */
    public static final String MEDIUM = "medium";

    /** The highest band. */
    public static final String HIGH = "high";
}
