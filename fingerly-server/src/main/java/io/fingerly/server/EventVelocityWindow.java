package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/** The four counts of one velocity window. Each is empty when it was not counted. */
public final class EventVelocityWindow {

    @JsonProperty("events")
    private Integer events;

    @JsonProperty("ip_events")
    private Integer ipEvents;

    @JsonProperty("distinct_networks")
    private Integer distinctNetworks;

    @JsonProperty("distinct_countries")
    private Integer distinctCountries;

    EventVelocityWindow() {}

    static void check(Shape shape) {
        shape.nullableInteger("events")
                .nullableInteger("ip_events")
                .nullableInteger("distinct_networks")
                .nullableInteger("distinct_countries");
    }

    /** Identifications of this visitor. */
    public Optional<Integer> getEvents() {
        return Optional.ofNullable(events);
    }

    /** Identifications from this address, by anyone. */
    public Optional<Integer> getIpEvents() {
        return Optional.ofNullable(ipEvents);
    }

    /** Networks this visitor was seen from. */
    public Optional<Integer> getDistinctNetworks() {
        return Optional.ofNullable(distinctNetworks);
    }

    /** Countries this visitor was seen from. */
    public Optional<Integer> getDistinctCountries() {
        return Optional.ofNullable(distinctCountries);
    }

    @Override
    public String toString() {
        return "[events=" + events + ", ipEvents=" + ipEvents + ", distinctNetworks=" + distinctNetworks
                + ", distinctCountries=" + distinctCountries + "]";
    }
}
