package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * How often an event's visitor and address were identified, over three
 * windows that each end with the event.
 *
 * <pre>{@code
 * event.getVelocity().ifPresent(velocity -> {
 *     int lastHour = velocity.getHours1().getEvents().orElse(0);
 * });
 * }</pre>
 */
public final class EventVelocity {

    @JsonProperty("minutes_5")
    private EventVelocityWindow minutes5;

    @JsonProperty("hours_1")
    private EventVelocityWindow hours1;

    @JsonProperty("hours_24")
    private EventVelocityWindow hours24;

    EventVelocity() {}

    static void check(Shape shape) {
        shape.object("minutes_5", EventVelocityWindow::check)
                .object("hours_1", EventVelocityWindow::check)
                .object("hours_24", EventVelocityWindow::check);
    }

    /** The 5 minutes up to and including this event. */
    public EventVelocityWindow getMinutes5() {
        return minutes5;
    }

    /** The hour up to and including this event. */
    public EventVelocityWindow getHours1() {
        return hours1;
    }

    /** The 24 hours up to and including this event. */
    public EventVelocityWindow getHours24() {
        return hours24;
    }

    @Override
    public String toString() {
        return "EventVelocity[minutes5=" + minutes5 + ", hours1=" + hours1 + ", hours24=" + hours24 + "]";
    }
}
