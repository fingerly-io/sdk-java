package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/** The autonomous system an event's address belongs to. */
public final class EventAsn {

    @JsonProperty("number")
    private int number;

    @JsonProperty("name")
    private String name;

    EventAsn() {}

    static void check(Shape shape) {
        shape.integer("number").nullableText("name");
    }

    /** The AS number, such as {@code 3320}. */
    public int getNumber() {
        return number;
    }

    /** The network's name. Empty when unknown. */
    public Optional<String> getName() {
        return Optional.ofNullable(name);
    }

    @Override
    public String toString() {
        return "AS" + number + (name == null ? "" : " " + name);
    }
}
