package io.fingerly.server;

/**
 * The {@link AiVerification#getResult()} values, as the exact strings the API
 * sends. The API can add values, so compare against these rather than assume
 * the list is complete.
 */
public final class AiVerificationResult {

    private AiVerificationResult() {}

    /** Confirmed to come from the operator it names. */
    public static final String PASS = "pass";

    /** The name is borrowed: the request did not come from that operator. */
    public static final String FAIL = "fail";

    /** It could not be confirmed; the name is only the client's claim. */
    public static final String NOT_ATTEMPTED = "not_attempted";
}
