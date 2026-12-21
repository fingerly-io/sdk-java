package io.fingerly.server;

/**
 * The operating systems {@link EventDevice#getOs()} can name, without a release.
 */
public final class OperatingSystem {

    private OperatingSystem() {}

    /** Android. */
    public static final String ANDROID = "Android";

    /** ChromeOS. */
    public static final String CHROMEOS = "ChromeOS";

    /** iOS and iPadOS. */
    public static final String IOS = "iOS";

    /** Linux. */
    public static final String LINUX = "Linux";

    /** macOS. An iPad asking for desktop sites also says macOS. */
    public static final String MACOS = "macOS";

    /** Windows. */
    public static final String WINDOWS = "Windows";
}
