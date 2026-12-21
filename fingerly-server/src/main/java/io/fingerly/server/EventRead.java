package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;

/**
 * One event read with {@link EventsService#get(String)}: the event object,
 * and what the archive and the consume route add beside it.
 */
public final class EventRead {

    @JsonProperty("event")
    private EventObject event;

    @JsonProperty("has_document")
    private boolean hasDocument;

    @JsonProperty("consumed_at")
    private Instant consumedAt;

    @JsonProperty("document")
    private JsonNode document;

    @JsonIgnore
    private transient JsonNode raw;

    @JsonIgnore
    private transient String rawJson;

    EventRead() {}

    static void check(Shape shape) {
        shape.object("event", EventObject::check)
                .bool("has_document")
                .nullableTime("consumed_at")
                .opaqueObject("document");
    }

    /** Checks and binds a whole event read body. */
    static EventRead from(byte[] body) {
        JsonNode tree = Json.tree(body);
        EventRead read = Json.convert(tree, EventRead.class, EventRead::check);
        read.raw = tree;
        read.rawJson = new String(body, StandardCharsets.UTF_8);
        read.event.attach(tree.get("event"), null);
        if (read.document != null && read.document.isNull()) {
            read.document = null;
        }
        return read;
    }

    /** The identification. */
    public EventObject getEvent() {
        return event;
    }

    /**
     * Whether the archived submission can be read now. An event read in the
     * seconds after it was identified is served before the archive is
     * written, so this is false at first and becomes true once it has been.
     */
    public boolean hasDocument() {
        return hasDocument;
    }

    /**
     * When the event was first consumed with
     * {@link EventsService#consume(String)}. Empty while it has not been.
     */
    public Optional<Instant> getConsumedAt() {
        return Optional.ofNullable(consumedAt);
    }

    /**
     * What Fingerly keeps of the submission, when {@link #hasDocument()} is
     * true and the archive answered in time: the scoring record and the IP
     * intelligence, with no raw signals, user agent or address.
     * {@link AttestationState} and {@link AttestationStatus} name the values
     * of {@code attestation.state} and {@code attestation.status}. Null
     * otherwise.
     *
     * <p>Its contents are deliberately opaque, not a public contract.
     */
    public JsonNode getDocument() {
        return document;
    }

    /**
     * The response body exactly as it arrived, so a key the API adds after
     * this SDK was released is reachable without an upgrade.
     */
    public JsonNode getRaw() {
        return raw;
    }

    /**
     * The response body as the JSON text it arrived as.
     *
     * <p>{@link #getRaw()} is a Jackson 2 {@code JsonNode}. Spring Boot 4
     * serializes controller results with Jackson 3, which does not know that
     * type and writes its accessors instead of the JSON, so return or embed
     * this string rather than the node.
     */
    public String getRawJson() {
        return rawJson;
    }

    @Override
    public String toString() {
        return "EventRead[event=" + event + ", hasDocument=" + hasDocument
                + ", consumedAt=" + consumedAt + "]";
    }
}
