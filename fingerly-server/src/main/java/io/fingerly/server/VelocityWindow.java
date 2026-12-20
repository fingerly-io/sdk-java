package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Identification counts over three trailing windows, each including the event itself. */
public final class VelocityWindow {

    @JsonProperty("minutes_5")
    private long minutes5;

    @JsonProperty("hours_1")
    private long hours1;

    @JsonProperty("hours_24")
    private long hours24;

    VelocityWindow() {}

    /** Identifications in the last five minutes. */
    public long getMinutes5() {
        return minutes5;
    }

    /** Identifications in the last hour. */
    public long getHours1() {
        return hours1;
    }

    /** Identifications in the last 24 hours. */
    public long getHours24() {
        return hours24;
    }

    @Override
    public String toString() {
        return "VelocityWindow[minutes5=" + minutes5 + ", hours1=" + hours1
                + ", hours24=" + hours24 + "]";
    }
}
