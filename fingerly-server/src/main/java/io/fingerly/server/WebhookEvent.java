package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Optional;

/**
 * A webhook delivery, read with {@link Webhooks#parse(byte[])}.
 *
 * <p>The data is typed by {@link #getType()}:
 * {@link WebhookEventType#IDENTIFICATION_COMPLETED} and
 * {@link WebhookEventType#VISITOR_SUSPECT} carry the event object
 * ({@link #getEvent()}), {@link WebhookEventType#IDENTIFICATION_REFUSED}
 * carries a {@link Refusal} ({@link #getRefusal()}), and every other type
 * leaves it as a tree ({@link #getData()}), so a new event type needs no SDK
 * upgrade.
 *
 * <pre>{@code
 * WebhookEvent delivery = Webhooks.parse(body);
 * switch (delivery.getType()) {
 *     case WebhookEventType.VISITOR_SUSPECT:
 *         EventObject event = delivery.getEvent().orElseThrow();
 *         // event.getRisk(), event.getSignals()
 *         break;
 *     case WebhookEventType.IDENTIFICATION_REFUSED:
 *         Refusal refusal = delivery.getRefusal().orElseThrow();
 *         break;
 *     default:
 *         // delivery.getData()
 * }
 * }</pre>
 */
public final class WebhookEvent {

    @JsonProperty("id")
    private String id;

    @JsonProperty("type")
    private String type;

    @JsonProperty("version")
    private int version;

    @JsonProperty("organization_id")
    private String organizationId;

    @JsonProperty("environment")
    private String environment;

    @JsonProperty("created_at")
    private Instant createdAt;

    @JsonProperty("data")
    private JsonNode data;

    @JsonIgnore
    private transient EventObject event;

    @JsonIgnore
    private transient Refusal refusal;

    WebhookEvent() {}

    static void check(Shape shape) {
        shape.text("id")
                .text("type")
                .integer("version")
                .text("organization_id")
                .text("environment")
                .time("created_at")
                .present("data");
    }

    /** Checks and binds a whole delivery, typing its data by the event type. */
    static WebhookEvent from(byte[] payload) {
        JsonNode tree = Json.tree(payload);
        WebhookEvent delivery = Json.convert(tree, WebhookEvent.class, WebhookEvent::check);
        JsonNode data = tree.get("data");
        if (WebhookEventType.IDENTIFICATION_COMPLETED.equals(delivery.type)
                || WebhookEventType.VISITOR_SUSPECT.equals(delivery.type)) {
            delivery.event = EventObject.from(data, null);
        } else if (WebhookEventType.IDENTIFICATION_REFUSED.equals(delivery.type)) {
            delivery.refusal = Json.convert(data, Refusal.class, Refusal::check);
        }
        return delivery;
    }

    /**
     * Identifies this delivery. Persist it to deduplicate: a webhook may
     * arrive more than once.
     */
    public String getId() {
        return id;
    }

    /** The event name, such as {@code identification.completed}. See {@link WebhookEventType}. */
    public String getType() {
        return type;
    }

    /** The envelope version. */
    public int getVersion() {
        return version;
    }

    /** The organization the event belongs to. */
    public String getOrganizationId() {
        return organizationId;
    }

    /** The deployment the event came from: {@code live} or {@code test}. See {@link WebhookEnvironment}. */
    public String getEnvironment() {
        return environment;
    }

    /** When the event happened. */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * The event object, on {@code identification.completed} and
     * {@code visitor.suspect}. Empty on every other type.
     */
    public Optional<EventObject> getEvent() {
        return Optional.ofNullable(event);
    }

    /** The refusal, on {@code identification.refused}. Empty on every other type. */
    public Optional<Refusal> getRefusal() {
        return Optional.ofNullable(refusal);
    }

    /** The data exactly as it arrived, whatever the type. */
    public JsonNode getData() {
        return data;
    }

    /**
     * {@link #getData()} as JSON text, or null when the event carried none.
     * Use this where the value is handed to Jackson 3 (Spring Boot 4), which
     * cannot serialize a Jackson 2 node.
     */
    public String getDataJson() {
        return data == null || data.isNull() ? null : data.toString();
    }

    @Override
    public String toString() {
        return "WebhookEvent[id=" + id + ", type=" + type + "]";
    }
}
