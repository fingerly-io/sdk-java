package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Optional;

/**
 * What is known about an event's address.
 *
 * <p>{@link #getAnonymity()} is what the address is.
 * {@link EventObject#getSignals()} is the scored evidence: what counted for
 * the project. The two can differ, for example an address classified
 * {@code vpn} while the {@code vpn} group is {@code not_found}, because the
 * project's weighting does not use the signal that fired.
 */
public final class EventNetwork {

    @JsonProperty("ip_network")
    private String ipNetwork;

    @JsonProperty("asn")
    private EventAsn asn;

    @JsonProperty("location")
    private EventLocation location;

    @JsonProperty("anonymity")
    private String anonymity;

    EventNetwork() {}

    static void check(Shape shape) {
        shape.text("ip_network")
                .nullableObject("asn", EventAsn::check)
                .nullableObject("location", EventLocation::check)
                .nullableText("anonymity");
    }

    /**
     * The network the request came from: an IPv4 /24 or an IPv6 /40, such as
     * {@code 203.0.113.0/24}. The API never returns the address itself.
     */
    public String getIpNetwork() {
        return ipNetwork;
    }

    /** The autonomous system announcing the address. Empty when unknown. */
    public Optional<EventAsn> getAsn() {
        return Optional.ofNullable(asn);
    }

    /** The country the address is in. Empty when unknown. */
    public Optional<EventLocation> getLocation() {
        return Optional.ofNullable(location);
    }

    /**
     * The kind of anonymizing network the address belongs to: {@code tor},
     * {@code relay}, {@code vpn}, {@code proxy} or {@code hosting}, or
     * {@code none} for an ordinary one. See {@link Anonymity}. Empty when the
     * address could not be classified.
     */
    public Optional<String> getAnonymity() {
        return Optional.ofNullable(anonymity);
    }

    @Override
    public String toString() {
        return "EventNetwork[" + ipNetwork + ", asn=" + asn + ", location=" + location
                + ", anonymity=" + anonymity + "]";
    }
}
