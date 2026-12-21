package io.fingerly.server;

/**
 * The outcome of {@link EventsService#verify(String, VerifyOptions)}.
 *
 * <p>{@link #getReason()} is one of the {@link VerifyReason} constants (the
 * {@code REASON_} constants here are the same strings), or {@code ""} when
 * {@link #isOk()}. It never reflects the score: score
 * policy stays with the caller.
 */
public final class VerifyResult {

    /** No event has this request id: never issued, or past retention. */
    public static final String REASON_NOT_FOUND = VerifyReason.NOT_FOUND;

    /** The event is older than the age limit. */
    public static final String REASON_TOO_OLD = VerifyReason.TOO_OLD;

    /** The event's tag is not the expected one. */
    public static final String REASON_TAG_MISMATCH = VerifyReason.TAG_MISMATCH;

    /** The submission was unidentifiable: its {@code visitor.identifiable} is false. */
    public static final String REASON_UNIDENTIFIABLE = VerifyReason.UNIDENTIFIABLE;

    /** The event was not scored: its {@code risk} is null. */
    public static final String REASON_UNSCORED = VerifyReason.UNSCORED;

    /** Another call consumed the event first. */
    public static final String REASON_ALREADY_CONSUMED = VerifyReason.ALREADY_CONSUMED;

    private final String reason;
    private final EventObject event;

    private VerifyResult(String reason, EventObject event) {
        this.reason = reason;
        this.event = event;
    }

    static VerifyResult ok(EventObject event) {
        return new VerifyResult("", event);
    }

    static VerifyResult failed(String reason, EventObject event) {
        return new VerifyResult(reason, event);
    }

    /** True when every check passed and, unless turned off, the event was consumed. */
    public boolean isOk() {
        return reason.isEmpty();
    }

    /** The first check that failed, as a {@code REASON_} value, or {@code ""} when ok. */
    public String getReason() {
        return reason;
    }

    /** The event object read, or null for {@link #REASON_NOT_FOUND}. */
    public EventObject getEvent() {
        return event;
    }

    @Override
    public String toString() {
        return "VerifyResult[ok=" + isOk() + ", reason=" + reason + ", event=" + event + "]";
    }
}
