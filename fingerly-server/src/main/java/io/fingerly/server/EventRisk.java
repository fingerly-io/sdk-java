package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/** An event's score, its level and the threshold that banded it. */
public final class EventRisk {

    @JsonProperty("score")
    private int score;

    @JsonProperty("level")
    private String level;

    @JsonProperty("threshold")
    private Integer threshold;

    EventRisk() {}

    static void check(Shape shape) {
        shape.integer("score").text("level").nullableInteger("threshold");
    }

    /** The weighted sum of the signals that counted, 0 to 65,535. */
    public int getScore() {
        return score;
    }

    /**
     * {@code low}, {@code medium} or {@code high}, against the project's
     * threshold. See {@link SuspectLevel}.
     */
    public String getLevel() {
        return level;
    }

    /**
     * The project's threshold the level was set against. Empty on an event
     * recorded before it was kept.
     */
    public Optional<Integer> getThreshold() {
        return Optional.ofNullable(threshold);
    }

    @Override
    public String toString() {
        return "EventRisk[score=" + score + ", level=" + level + ", threshold=" + threshold + "]";
    }
}
