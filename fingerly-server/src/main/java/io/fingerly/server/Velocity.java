package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/**
 * How often an event's visitor and its address were identified, and from how
 * many distinct networks and countries the visitor came, in the five minutes,
 * hour and day before and including the event.
 *
 * <p>Every count covers the event's project, environment and platform.
 */
public final class Velocity {

    private VelocityWindow events;

    @JsonProperty("ip_events")
    private VelocityWindow ipEvents;

    @JsonProperty("distinct_networks")
    private VelocityWindow distinctNetworks;

    @JsonProperty("distinct_countries")
    private VelocityWindow distinctCountries;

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
     * five-minute count covers the last five to ten minutes; the hour and day
     * counts cover at least their window and at most five minutes or an hour
     * more. Empty when the server sent none.
     */
    public Optional<VelocityWindow> getIpEvents() {
        return Optional.ofNullable(ipEvents);
    }

    /**
     * Distinct networks (an IPv4 /24 or an IPv6 /40) this visitor (an install,
     * in an app) came from, including this event's. Each window is exact to the
     * minute. At most 48, meaning 48 or more, and it can rarely be one low. A
     * dual-stack visitor or one behind a relay that rotates exits counts each
     * network. Empty when the server sent none.
     */
    public Optional<VelocityWindow> getDistinctNetworks() {
        return Optional.ofNullable(distinctNetworks);
    }

    /**
     * Distinct countries this visitor (an install, in an app) came from,
     * including this event's. Each window is exact to the minute. At most 16,
     * meaning 16 or more. Empty when the server sent none.
     */
    public Optional<VelocityWindow> getDistinctCountries() {
        return Optional.ofNullable(distinctCountries);
    }

    @Override
    public String toString() {
        return "Velocity[events=" + events + ", ipEvents=" + ipEvents
                + ", distinctNetworks=" + distinctNetworks
                + ", distinctCountries=" + distinctCountries + "]";
    }
}
