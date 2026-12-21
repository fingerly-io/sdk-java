package io.fingerly.server;

/**
 * The {@link EventNetwork#getAnonymity()} values, as the exact strings the API
 * sends. The accessor is empty when the address could not be classified.
 *
 * <pre>{@code
 * boolean overTor = event.getNetwork()
 *         .flatMap(EventNetwork::getAnonymity)
 *         .map(Anonymity.TOR::equals)
 *         .orElse(false);
 * }</pre>
 */
public final class Anonymity {

    private Anonymity() {}

    /** A Tor exit node. */
    public static final String TOR = "tor";

    /** A privacy relay such as Apple's Private Relay. */
    public static final String RELAY = "relay";

    /** A reported VPN endpoint. */
    public static final String VPN = "vpn";

    /** A proxy. */
    public static final String PROXY = "proxy";

    /** A hosting or datacenter network. */
    public static final String HOSTING = "hosting";

    /** An ordinary address, on no anonymizing network. */
    public static final String NONE = "none";
}
