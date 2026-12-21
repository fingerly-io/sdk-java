package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The SDK that sent an event's report, and the key it used. */
public final class EventSdk {

    @JsonProperty("platform")
    private String platform;

    @JsonProperty("version")
    private String version;

    @JsonProperty("key_id")
    private String keyId;

    EventSdk() {}

    static void check(Shape shape) {
        shape.text("platform").text("version").text("key_id");
    }

    /**
     * The SDK that sent the report: {@code web}, {@code ios},
     * {@code android}, or a bridge such as {@code react-native-ios}. See
     * {@link SdkPlatform}.
     */
    public String getPlatform() {
        return platform;
    }

    /** The SDK's version. */
    public String getVersion() {
        return version;
    }

    /** The SDK key the report was sent with. */
    public String getKeyId() {
        return keyId;
    }

    @Override
    public String toString() {
        return "EventSdk[" + platform + "/" + version + ", keyId=" + keyId + "]";
    }
}
