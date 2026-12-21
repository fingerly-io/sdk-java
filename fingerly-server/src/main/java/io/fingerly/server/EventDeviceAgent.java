package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/** The browser or app that sent an event's report. */
public final class EventDeviceAgent {

    @JsonProperty("name")
    private String name;

    @JsonProperty("version")
    private String version;

    EventDeviceAgent() {}

    static void check(Shape shape) {
        shape.text("name").nullableText("version");
    }

    /**
     * The browser or app by name, such as {@code Chrome} or {@code iOS App}.
     * {@link Browser} names the browsers; other values appear too.
     */
    public String getName() {
        return name;
    }

    /** The browser's major version. Empty on an app. */
    public Optional<String> getVersion() {
        return Optional.ofNullable(version);
    }

    @Override
    public String toString() {
        return version == null ? name : name + " " + version;
    }
}
