package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Optional;

/**
 * One identification, in the one shape every surface answers it in: the
 * event read and list, and the {@code identification.completed} and
 * {@code visitor.suspect} webhooks.
 *
 * <p>Every key is always sent. A key with no value is null on the wire, and
 * its getter here returns an empty {@link Optional}; a getter that returns a
 * plain value never returns null.
 *
 * <pre>{@code
 * EventObject event = fingerly.events().get(requestId).getEvent();
 * if (event.getVisitor().isIdentifiable()) {
 *     String visitorId = event.getVisitor().getId().orElseThrow();
 * }
 * event.getRisk().ifPresent(risk -> {
 *     if (SuspectLevel.HIGH.equals(risk.getLevel())) {
 *         // review, with risk.getScore()
 *     }
 * });
 * }</pre>
 *
 * <p>Values from a closed list, such as {@link #getState()}, are plain
 * strings, so a value the API adds later still decodes: compare them with the
 * constants classes and keep a default branch.
 */
public final class EventObject {

    @JsonProperty("request_id")
    private String requestId;

    @JsonProperty("project_id")
    private String projectId;

    @JsonProperty("occurred_at")
    private Instant occurredAt;

    @JsonProperty("environment")
    private String environment;

    @JsonProperty("origin")
    private String origin;

    @JsonProperty("tag")
    private String tag;

    @JsonProperty("state")
    private String state;

    @JsonProperty("state_reason")
    private String stateReason;

    @JsonProperty("page")
    private EventPage page;

    @JsonProperty("visitor")
    private EventVisitor visitor;

    @JsonProperty("risk")
    private EventRisk risk;

    @JsonProperty("signals")
    private EventSignals signals;

    @JsonProperty("device")
    private EventDevice device;

    @JsonProperty("sdk")
    private EventSdk sdk;

    @JsonProperty("network")
    private EventNetwork network;

    @JsonProperty("velocity")
    private EventVelocity velocity;

    @JsonIgnore
    private transient JsonNode raw;

    @JsonIgnore
    private transient String rawJson;

    EventObject() {}

    /** The keys every event object carries, and the type of each. */
    static void check(Shape shape) {
        shape.text("request_id")
                .text("project_id")
                .time("occurred_at")
                .text("environment")
                .nullableText("origin")
                .nullableText("tag")
                .text("state")
                .nullableText("state_reason")
                .nullableObject("page", EventPage::check)
                .object("visitor", EventVisitor::check)
                .nullableObject("risk", EventRisk::check)
                .nullableObject("signals", EventSignals::check)
                .object("device", EventDevice::check)
                .object("sdk", EventSdk::check)
                .nullableObject("network", EventNetwork::check)
                .nullableObject("velocity", EventVelocity::check);
    }

    /** Checks and binds one event object read from {@code tree}. */
    static EventObject from(JsonNode tree, String rawJson) {
        EventObject event = Json.convert(tree, EventObject.class, EventObject::check);
        event.attach(tree, rawJson);
        return event;
    }

    /** Keeps the object as it arrived, after it was bound inside a larger answer. */
    void attach(JsonNode tree, String json) {
        this.raw = tree;
        this.rawJson = json != null ? json : tree.toString();
    }

    /** Identifies this identification: what {@link EventsService#get(String)} reads. */
    public String getRequestId() {
        return requestId;
    }

    /** The project of the key that sent the report, a UUID. */
    public String getProjectId() {
        return projectId;
    }

    /** When the identification happened. */
    public Instant getOccurredAt() {
        return occurredAt;
    }

    /** The environment of the key that sent the report. See {@link Environment}. */
    public String getEnvironment() {
        return environment;
    }

    /**
     * The page origin a browser sent, such as {@code https://shop.example.com}.
     * Empty when there was none, as from an app.
     */
    public Optional<String> getOrigin() {
        return Optional.ofNullable(origin);
    }

    /** The tag the SDK was given, echoed back. Empty when none was set. */
    public Optional<String> getTag() {
        return Optional.ofNullable(tag);
    }

    /**
     * {@code enriched}, or {@code unavailable} when the address could not be
     * looked up. See {@link EventState}.
     */
    public String getState() {
        return state;
    }

    /**
     * Why the event is unavailable, as a short stable token (see
     * {@link StateReason}). Empty when the state is {@code enriched}.
     */
    public Optional<String> getStateReason() {
        return Optional.ofNullable(stateReason);
    }

    /** The page the report came from. Empty when the report named none. */
    public Optional<EventPage> getPage() {
        return Optional.ofNullable(page);
    }

    /** Who the visitor is. */
    public EventVisitor getVisitor() {
        return visitor;
    }

    /**
     * The score and its level. Empty when the event was not scored, which
     * must not be read as a score of zero: a visitor about whom nothing fired
     * scores 0, while an event that was never scored has no score at all.
     */
    public Optional<EventRisk> getRisk() {
        return Optional.ofNullable(risk);
    }

    /** Every signal group and what it found. Empty when the event was not scored. */
    public Optional<EventSignals> getSignals() {
        return Optional.ofNullable(signals);
    }

    /** What the report came from. */
    public EventDevice getDevice() {
        return device;
    }

    /** The SDK that sent the report and the key it used. */
    public EventSdk getSdk() {
        return sdk;
    }

    /** What is known about the address. Empty when the address was unusable. */
    public Optional<EventNetwork> getNetwork() {
        return Optional.ofNullable(network);
    }

    /**
     * How often this visitor and this address were identified, over three
     * windows. Empty when nothing was counted.
     */
    public Optional<EventVelocity> getVelocity() {
        return Optional.ofNullable(velocity);
    }

    /**
     * The event object exactly as it arrived, so a key the API adds after
     * this SDK was released is reachable without an upgrade.
     */
    public JsonNode getRaw() {
        return raw;
    }

    /**
     * The event object as JSON text.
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
        return "EventObject[requestId=" + requestId
                + ", visitorId=" + (visitor == null ? null : visitor.getId().orElse(null))
                + ", riskLevel=" + (risk == null ? null : risk.getLevel()) + "]";
    }
}
