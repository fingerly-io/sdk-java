package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/** What an event's report came from. */
public final class EventDevice {

    @JsonProperty("platform")
    private String platform;

    @JsonProperty("kind")
    private String kind;

    @JsonProperty("os")
    private String os;

    @JsonProperty("agent")
    private EventDeviceAgent agent;

    EventDevice() {}

    static void check(Shape shape) {
        shape.text("platform")
                .nullableText("kind")
                .nullableText("os")
                .nullableObject("agent", EventDeviceAgent::check);
    }

    /**
     * What the report was scored as: {@code web}, {@code android} or
     * {@code ios}. See {@link Platform}.
     */
    public String getPlatform() {
        return platform;
    }

    /**
     * {@code desktop}, {@code mobile}, {@code tablet} or {@code server}. See
     * {@link DeviceKind}. Empty when unknown.
     */
    public Optional<String> getKind() {
        return Optional.ofNullable(kind);
    }

    /**
     * The operating system, without a release. See {@link OperatingSystem}.
     * Empty when unknown.
     */
    public Optional<String> getOs() {
        return Optional.ofNullable(os);
    }

    /** The browser or app that sent the report. Empty when unknown. */
    public Optional<EventDeviceAgent> getAgent() {
        return Optional.ofNullable(agent);
    }

    @Override
    public String toString() {
        return "EventDevice[platform=" + platform + ", kind=" + kind + ", os=" + os + ", agent=" + agent + "]";
    }
}
