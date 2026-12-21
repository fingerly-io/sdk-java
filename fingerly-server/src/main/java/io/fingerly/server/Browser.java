package io.fingerly.server;

/**
 * The browsers {@link EventDeviceAgent#getName()} can name. That field also names apps, crawlers, AI agents
 * and tools, so it is not a closed set: compare with these and let any other value through.
 */
public final class Browser {

    private Browser() {}

    /** Brave. */
    public static final String BRAVE = "Brave";

    /** Chrome, and a browser that names itself nowhere, such as Vivaldi by default. */
    public static final String CHROME = "Chrome";

    /** DuckDuckGo. */
    public static final String DUCKDUCKGO = "DuckDuckGo";

    /** Edge. */
    public static final String EDGE = "Edge";

    /** Firefox, and Tor Browser on Android, which presents itself as Firefox. */
    public static final String FIREFOX = "Firefox";

    /** Opera. */
    public static final String OPERA = "Opera";

    /** Safari. */
    public static final String SAFARI = "Safari";

    /** Samsung Internet. */
    public static final String SAMSUNG_INTERNET = "Samsung Internet";

    /** Tor Browser. Its version is that of the Firefox it is built on. */
    public static final String TOR_BROWSER = "Tor Browser";

    /** Vivaldi, when its user lets it name itself. */
    public static final String VIVALDI = "Vivaldi";

    /** Yandex Browser. */
    public static final String YANDEX_BROWSER = "Yandex Browser";
}
