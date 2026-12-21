package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/** One signal that counts in a signal group. */
public final class EventFiredSignal {

    @JsonProperty("signal")
    private String signal;

    @JsonProperty("weight")
    private int weight;

    @JsonProperty("confidence")
    private String confidence;

    EventFiredSignal() {}

    static void check(Shape shape) {
        shape.text("signal").integer("weight").nullableText("confidence");
    }

    /** The signal, such as {@code vpn_public}. See {@link Signal}. */
    public String getSignal() {
        return signal;
    }

    /** What this signal added to the score, as weighted when the event was scored. */
    public int getWeight() {
        return weight;
    }

    /**
     * {@code low}, {@code medium} or {@code high}: how sure the signal is.
     * See {@link Confidence}. Empty when it carries none.
     */
    public Optional<String> getConfidence() {
        return Optional.ofNullable(confidence);
    }

    @Override
    public String toString() {
        return signal + "=" + weight + (confidence == null ? "" : "/" + confidence);
    }
}
