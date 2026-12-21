package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The page an event's report came from. */
public final class EventPage {

    @JsonProperty("host")
    private String host;

    @JsonProperty("path")
    private String path;

    EventPage() {}

    static void check(Shape shape) {
        shape.text("host").text("path");
    }

    /** The page's host, such as {@code shop.example.com}. */
    public String getHost() {
        return host;
    }

    /** The page's path; {@code /} when the report named only a host. */
    public String getPath() {
        return path;
    }

    @Override
    public String toString() {
        return "EventPage[" + host + path + "]";
    }
}
