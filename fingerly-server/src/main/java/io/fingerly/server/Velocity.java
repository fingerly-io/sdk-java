package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/**
 * How often an event's visitor and its address were identified in the five
 * minutes, hour and day before and including the event.
 *
 * <p>Both counts cover the event's project, environment and platform.
 */
public final class Velocity {

    private VelocityWindow events;

    @JsonProperty("ip_events")
    private VelocityWindow ipEvents;

    Velocity() {}

    /**
     * Identifications of this visitor (an install, in an app). The five-minute
     * count is exact; the hour and day counts cover at least their window and
     * at most five minutes or an hour more. Empty when the server sent none.
     */
    public Optional<VelocityWindow> getEvents() {
        return Optional.ofNullable(events);
    }

    /**
     * Identifications from this event's address, by any visitor. The
     * five-minute count covers the last five to ten minutes. Empty when the
     * server sent none.
     */
    public Optional<VelocityWindow> getIpEvents() {
        return Optional.ofNullable(ipEvents);
    }

    @Override
    public String toString() {
        return "Velocity[events=" + events + ", ipEvents=" + ipEvents + "]";
    }
}
