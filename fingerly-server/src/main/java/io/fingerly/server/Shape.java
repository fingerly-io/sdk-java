package io.fingerly.server;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Checks a decoded tree against the shape the API promises, before Jackson
 * binds it.
 *
 * <p>Every key of the event object is always sent, with {@code null} where it
 * has no value. Jackson's field binding would read a missing key as null and
 * a wrong type as a guess, so a body that is not the documented shape would
 * reach the caller as quiet nulls. This check turns it into one
 * {@link FingerlyException} instead. Keys it does not name are left alone: a
 * key the API adds later must not break a reader.
 *
 * <p>The messages name the key, never its value.
 */
final class Shape {

    /** Thrown on the first key that does not fit; the caller rewraps it. */
    static final class Invalid extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Invalid(String message) {
            super(message, null, false, false);
        }
    }

    private final JsonNode node;
    private final String path;

    private Shape(JsonNode node, String path) {
        this.node = node;
        this.path = path;
    }

    /** Starts a check on an object; anything else fails. */
    static Shape of(JsonNode node, String path) {
        if (node == null || !node.isObject()) {
            throw new Invalid(path + " is not an object");
        }
        return new Shape(node, path);
    }

    private String at(String key) {
        return path.isEmpty() ? key : path + "." + key;
    }

    private JsonNode need(String key) {
        JsonNode value = node.get(key);
        if (value == null) {
            throw new Invalid(at(key) + " is missing");
        }
        return value;
    }

    private JsonNode needNonNull(String key) {
        JsonNode value = need(key);
        if (value.isNull()) {
            throw new Invalid(at(key) + " is null");
        }
        return value;
    }

    /** A string that is never null. */
    Shape text(String key) {
        if (!needNonNull(key).isTextual()) {
            throw new Invalid(at(key) + " is not a string");
        }
        return this;
    }

    /** A string or null. */
    Shape nullableText(String key) {
        JsonNode value = need(key);
        if (!value.isNull() && !value.isTextual()) {
            throw new Invalid(at(key) + " is not a string");
        }
        return this;
    }

    /** An RFC 3339 time that is never null. */
    Shape time(String key) {
        text(key);
        checkTime(key, node.get(key));
        return this;
    }

    /** An RFC 3339 time or null. */
    Shape nullableTime(String key) {
        nullableText(key);
        JsonNode value = node.get(key);
        if (!value.isNull()) {
            checkTime(key, value);
        }
        return this;
    }

    private void checkTime(String key, JsonNode value) {
        try {
            Json.rfc3339(value.asText());
        } catch (DateTimeParseException unreadable) {
            throw new Invalid(at(key) + " is not an RFC 3339 time");
        }
    }

    /** A whole number that fits an {@code int} and is never null. */
    Shape integer(String key) {
        JsonNode value = needNonNull(key);
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new Invalid(at(key) + " is not a whole number");
        }
        return this;
    }

    /** A whole number that fits an {@code int}, or null. */
    Shape nullableInteger(String key) {
        JsonNode value = need(key);
        if (!value.isNull() && (!value.isIntegralNumber() || !value.canConvertToInt())) {
            throw new Invalid(at(key) + " is not a whole number");
        }
        return this;
    }

    /** A boolean, which the API never sends as null. */
    Shape bool(String key) {
        if (!needNonNull(key).isBoolean()) {
            throw new Invalid(at(key) + " is not a boolean");
        }
        return this;
    }

    /** An object that is never null, checked by {@code inner}. */
    Shape object(String key, Consumer<Shape> inner) {
        inner.accept(of(needNonNull(key), at(key)));
        return this;
    }

    /** An object or null, checked by {@code inner} when it is an object. */
    Shape nullableObject(String key, Consumer<Shape> inner) {
        JsonNode value = need(key);
        if (!value.isNull()) {
            inner.accept(of(value, at(key)));
        }
        return this;
    }

    /** Any JSON object or null, not looked into. */
    Shape opaqueObject(String key) {
        JsonNode value = need(key);
        if (!value.isNull() && !value.isObject()) {
            throw new Invalid(at(key) + " is not an object");
        }
        return this;
    }

    /** Any value at all, as long as the key is there. */
    Shape present(String key) {
        need(key);
        return this;
    }

    /** A list that is never null, each item an object checked by {@code item}. */
    Shape list(String key, Consumer<Shape> item) {
        JsonNode value = needNonNull(key);
        if (!value.isArray()) {
            throw new Invalid(at(key) + " is not a list");
        }
        for (int i = 0; i < value.size(); i++) {
            item.accept(of(value.get(i), at(key) + "[" + i + "]"));
        }
        return this;
    }

    /**
     * Every value of this object, known keys and keys added later alike, is
     * null or an object checked by {@code entry}. The keys in
     * {@code required} must be there.
     */
    Shape entries(Iterable<String> required, Consumer<Shape> entry) {
        for (String key : required) {
            need(key);
        }
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            if (!field.getValue().isNull()) {
                entry.accept(of(field.getValue(), at(field.getKey())));
            }
        }
        return this;
    }
}
