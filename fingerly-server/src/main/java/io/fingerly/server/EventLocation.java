package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The country an event's address is in. */
public final class EventLocation {

    @JsonProperty("country_code")
    private String countryCode;

    @JsonProperty("country_name")
    private String countryName;

    EventLocation() {}

    static void check(Shape shape) {
        shape.text("country_code").text("country_name");
    }

    /** The ISO 3166 two letter country code, such as {@code DE}. */
    public String getCountryCode() {
        return countryCode;
    }

    /** The country's English name. */
    public String getCountryName() {
        return countryName;
    }

    @Override
    public String toString() {
        return countryCode;
    }
}
