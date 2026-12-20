package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Optional;

/**
 * When an event's visitor was first and last seen, as of that event.
 *
 * <p>Visitors are per project, so a visit in another environment of the same
 * project counts.
 */
public final class VisitorTimes {

    @JsonProperty("first_seen_at")
    private Instant firstSeenAt;

    @JsonProperty("last_seen_at")
    private Instant lastSeenAt;

    VisitorTimes() {}

    /** Returns the times when they carry the first sighting, so it is never null on a present value. */
    static VisitorTimes complete(VisitorTimes times) {
        return times == null || times.firstSeenAt == null ? null : times;
    }

    /** When this visitor ID was created in the project. Never null. */
    public Instant getFirstSeenAt() {
        return firstSeenAt;
    }

    /**
     * The last time this visitor was identified before this event. Exact
     * within the last 25 hours, otherwise to within a day. Empty for a new
     * visitor.
     */
    public Optional<Instant> getLastSeenAt() {
        return Optional.ofNullable(lastSeenAt);
    }

    @Override
    public String toString() {
        return "VisitorTimes[firstSeenAt=" + firstSeenAt + ", lastSeenAt=" + lastSeenAt + "]";
    }
}
