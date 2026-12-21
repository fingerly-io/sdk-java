package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Optional;

/** Who an event's visitor is. */
public final class EventVisitor {

    @JsonProperty("id")
    private String id;

    @JsonProperty("kind")
    private String kind;

    @JsonProperty("identifiable")
    private boolean identifiable;

    @JsonProperty("is_new")
    private boolean isNew;

    @JsonProperty("confidence")
    private int confidence;

    @JsonProperty("first_seen_at")
    private Instant firstSeenAt;

    @JsonProperty("last_seen_at")
    private Instant lastSeenAt;

    @JsonProperty("ai")
    private AiAgent ai;

    EventVisitor() {}

    static void check(Shape shape) {
        shape.nullableText("id")
                .text("kind")
                .bool("identifiable")
                .bool("is_new")
                .integer("confidence")
                .nullableTime("first_seen_at")
                .nullableTime("last_seen_at")
                .nullableObject("ai", AiAgent::check);
    }

    /**
     * Who this visitor is, stable across their visits. Empty when
     * {@link #isIdentifiable()} is false.
     */
    public Optional<String> getId() {
        return Optional.ofNullable(id);
    }

    /**
     * {@code human}, {@code ai_bot}, {@code automation} or
     * {@code search_crawler}. See {@link VisitorKind}.
     */
    public String getKind() {
        return kind;
    }

    /** False when the report carried too little to identify anyone. */
    public boolean isIdentifiable() {
        return identifiable;
    }

    /**
     * Whether this is the first time this visitor has been seen; false when
     * {@link #isIdentifiable()} is false.
     */
    public boolean isNew() {
        return isNew;
    }

    /** How sure the identification is, 0 to 100; 0 when {@link #isIdentifiable()} is false. */
    public int getConfidence() {
        return confidence;
    }

    /**
     * When this visitor was first seen. Empty when {@link #isIdentifiable()}
     * is false or the time was not recorded.
     */
    public Optional<Instant> getFirstSeenAt() {
        return Optional.ofNullable(firstSeenAt);
    }

    /** When this visitor was seen before this event. Empty on a first visit. */
    public Optional<Instant> getLastSeenAt() {
        return Optional.ofNullable(lastSeenAt);
    }

    /**
     * The AI agent, when {@link #getKind()} is {@link VisitorKind#AI_BOT}.
     * Empty otherwise.
     */
    public Optional<AiAgent> getAi() {
        return Optional.ofNullable(ai);
    }

    @Override
    public String toString() {
        return "EventVisitor[id=" + id + ", kind=" + kind + ", identifiable=" + identifiable + "]";
    }
}
