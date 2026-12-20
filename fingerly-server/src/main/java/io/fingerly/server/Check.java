package io.fingerly.server;

/**
 * What one signal group's check found on an event.
 *
 * <p>{@link #getResult()} is never null on a check the SDK hands out. The other
 * fields each belong to one result: {@link #getConfidence()} to
 * {@link CheckResult#FOUND}, {@link #isPartial()} to
 * {@link CheckResult#NOT_FOUND} and {@link #getReason()} to
 * {@link CheckResult#NOT_CHECKED}.
 */
public final class Check {

    private String result;
    private String reason;
    private String confidence;
    private boolean partial;

    Check() {}

    /** Returns the check when it carries a result, so no present check has a null result. */
    static Check complete(Check check) {
        return check == null || check.result == null ? null : check;
    }

    /** {@code found}, {@code not_found} or {@code not_checked}. See {@link CheckResult}. */
    public String getResult() {
        return result;
    }

    /**
     * Why the group was not checked, such as {@code no_history} (see
     * {@link CheckReason}). Null unless the result is {@code not_checked}. New
     * reasons may appear, so keep a default branch.
     */
    public String getReason() {
        return reason;
    }

    /**
     * {@code low}, {@code medium} or {@code high}: the strongest confidence
     * among the group's triggers. See {@link Confidence}. Null unless the
     * result is {@code found}.
     */
    public String getConfidence() {
        return confidence;
    }

    /**
     * True when the result is {@code not_found} and some of the group's checks
     * could not run on this event.
     */
    public boolean isPartial() {
        return partial;
    }

    @Override
    public String toString() {
        StringBuilder out = new StringBuilder("Check[").append(result);
        if (reason != null) {
            out.append(", reason=").append(reason);
        }
        if (confidence != null) {
            out.append(", confidence=").append(confidence);
        }
        if (partial) {
            out.append(", partial");
        }
        return out.append(']').toString();
    }
}
