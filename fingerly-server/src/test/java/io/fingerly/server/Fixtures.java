package io.fingerly.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.function.Consumer;

/** Bodies the tests reuse, kept out of the assertions that read them. */
final class Fixtures {

    static final String SECRET_KEY = "fly_sk_development_test";
    static final String PROXY_KEY = "fly_px_development_test";
    static final String PUBLIC_KEY = "fly_pk_development_test";
    static final String REQUEST_ID = "0199a963-e400-7000-8000-000000000001";

    static final Path CONTRACT =
            Path.of(System.getProperty("fingerly.contract.dir", "../contract"));

    private Fixtures() {}

    /** The vendored {@code fixtures.json}. */
    static JsonNode contract() {
        try {
            return Json.MAPPER.readTree(Files.readAllBytes(CONTRACT.resolve("fixtures.json")));
        } catch (IOException cause) {
            throw new UncheckedIOException(cause);
        }
    }

    /** One response fixture of {@code fixtures.json} by name: status, schema and body. */
    static JsonNode response(String name) {
        for (JsonNode fixture : contract().path("responses")) {
            if (name.equals(fixture.path("name").asText())) {
                return fixture;
            }
        }
        throw new AssertionError("no fixture named " + name);
    }

    /** A copy of one fixture's body, free to edit. */
    static ObjectNode body(String name) {
        return response(name).path("body").deepCopy();
    }

    /**
     * The contract's web event object, with {@link #REQUEST_ID} and an
     * {@code occurred_at} of now, so a verify test sees a fresh event.
     */
    static ObjectNode eventObject() {
        ObjectNode event = body("event_web");
        event.put("request_id", REQUEST_ID);
        event.put("occurred_at", Instant.now().toString());
        return event;
    }

    /** An event read answer around {@link #eventObject()}. */
    static String event() {
        return event(edit -> { });
    }

    /** An event read answer around {@link #eventObject()}, changed by {@code edit} first. */
    static String event(Consumer<ObjectNode> edit) {
        ObjectNode event = eventObject();
        edit.accept(event);
        ObjectNode read = Json.MAPPER.createObjectNode();
        read.set("event", event);
        read.put("has_document", false);
        read.putNull("consumed_at");
        read.putNull("document");
        return read.toString();
    }

    /** One nested object of an event object, to edit in place. */
    static ObjectNode at(ObjectNode event, String key) {
        return (ObjectNode) event.get(key);
    }

    /** The API's structured error envelope. */
    static String error(String code, int status) {
        return "{\"error\":{\"code\":\"" + code + "\",\"message\":\"Synthetic\",\"status\":"
                + status + "},\"request_id\":\"trace\"}";
    }

    /** An empty page. */
    static String page() {
        return "{\"rows\":[],\"page\":1,\"page_size\":10}";
    }

    /**
     * Throws a checked exception from code whose signature declares none, as
     * a Kotlin lambda or a Lombok {@code @SneakyThrows} method can.
     */
    static RuntimeException sneaky(Throwable failure) {
        Fixtures.<RuntimeException>raise(failure);
        return new IllegalStateException("unreachable");
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void raise(Throwable failure) throws T {
        throw (T) failure;
    }
}
