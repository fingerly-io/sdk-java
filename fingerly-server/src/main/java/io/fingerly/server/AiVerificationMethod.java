package io.fingerly.server;

/**
 * The {@link AiVerification#getMethod()} values, as the exact strings the API
 * sends: which check confirmed an AI agent's claimed identity. The API can add
 * values, so compare against these rather than assume the list is complete.
 */
public final class AiVerificationMethod {

    private AiVerificationMethod() {}

    /** The {@code signature} check. */
    public static final String SIGNATURE = "signature";

    /** The {@code ip_list} check. */
    public static final String IP_LIST = "ip_list";

    /** The {@code reverse_dns} check. */
    public static final String REVERSE_DNS = "reverse_dns";

    /** It could not be confirmed. */
    public static final String NONE = "none";
}
