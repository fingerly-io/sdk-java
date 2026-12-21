package io.fingerly.server;

/**
 * The {@link EventObject#getStateReason()} values, as the exact strings the
 * API sends: why an event's state is {@link EventState#UNAVAILABLE}. New
 * reasons may appear, so keep a default branch.
 */
public final class StateReason {

    private StateReason() {}

    /** No IP database is configured. */
    public static final String NO_IP_DATABASE = "no-ip-database";

    /** The request's address could not be used for a lookup. */
    public static final String CLIENT_ADDRESS_UNUSABLE = "client-address-unusable";

    /** The IP database had not finished loading. */
    public static final String IP_DATABASE_NOT_LOADED = "ip-database-not-loaded";

    /** The IP database's record for the address could not be read. */
    public static final String IP_DATABASE_RECORD_UNREADABLE = "ip-database-record-unreadable";

    /** No address lookup is configured on the server. */
    public static final String NO_ENRICHER_CONFIGURED = "no-enricher-configured";

    /** Any other reason. */
    public static final String UNKNOWN = "unknown";
}
