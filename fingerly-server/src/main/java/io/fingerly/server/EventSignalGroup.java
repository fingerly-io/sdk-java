package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * What one signal group found on an event.
 *
 * <p>{@link #getResult()} decides which other values carry meaning:
 * {@link #getConfidence()} and {@link #getFired()} belong to
 * {@link CheckResult#FOUND}, {@link #isPartial()} to
 * {@link CheckResult#NOT_FOUND} and {@link #getReason()} to
 * {@link CheckResult#NOT_CHECKED}.
 */
public final class EventSignalGroup {

    @JsonProperty("result")
    private String result;

    @JsonProperty("confidence")
    private String confidence;

    @JsonProperty("partial")
    private boolean partial;

    @JsonProperty("reason")
    private String reason;

    @JsonProperty("fired")
    private List<EventFiredSignal> fired;

    EventSignalGroup() {}

    static void check(Shape shape) {
        shape.text("result")
                .nullableText("confidence")
                .bool("partial")
                .nullableText("reason")
                .list("fired", EventFiredSignal::check);
    }

    /** {@code found}, {@code not_found} or {@code not_checked}. See {@link CheckResult}. */
    public String getResult() {
        return result;
    }

    /**
     * {@code low}, {@code medium} or {@code high}: how sure the group's
     * strongest signal is. See {@link Confidence}. Empty unless the result is
     * {@code found}.
     */
    public Optional<String> getConfidence() {
        return Optional.ofNullable(confidence);
    }

    /**
     * True when the result is {@code not_found} and the group was answered
     * with part of what it reads.
     */
    public boolean isPartial() {
        return partial;
    }

    /**
     * Why the group was not checked, such as {@code no_history} (see
     * {@link CheckReason}). Empty unless the result is {@code not_checked}.
     */
    public Optional<String> getReason() {
        return Optional.ofNullable(reason);
    }

    /**
     * The signals that counted in this group, each with its weight. Never
     * null; empty unless the result is {@code found}.
     */
    public List<EventFiredSignal> getFired() {
        return fired == null ? Collections.emptyList() : Collections.unmodifiableList(fired);
    }

    @Override
    public String toString() {
        StringBuilder out = new StringBuilder("EventSignalGroup[").append(result);
        if (confidence != null) {
            out.append(", confidence=").append(confidence);
        }
        if (partial) {
            out.append(", partial");
        }
        if (reason != null) {
            out.append(", reason=").append(reason);
        }
        if (fired != null && !fired.isEmpty()) {
            out.append(", fired=").append(fired);
        }
        return out.append(']').toString();
    }
}
