package io.fingerly.server;

/**
 * The SDKs {@link EventSdk#getPlatform()} can name. It is finer than the scoring profile in
 * {@link EventDevice#getPlatform()}: a Flutter app on iOS is scored as iOS.
 */
public final class SdkPlatform {

    private SdkPlatform() {}

    /** The browser SDK, and the framework packages built on it. */
    public static final String WEB = "web";

    /** The iOS SDK. */
    public static final String IOS = "ios";

    /** The Android SDK. */
    public static final String ANDROID = "android";

    /** React Native on iOS. */
    public static final String REACT_NATIVE_IOS = "react-native-ios";

    /** React Native on Android. */
    public static final String REACT_NATIVE_ANDROID = "react-native-android";

    /** Flutter on iOS. */
    public static final String FLUTTER_IOS = "flutter-ios";

    /** Flutter on Android. */
    public static final String FLUTTER_ANDROID = "flutter-android";

    /** Lynx on iOS. */
    public static final String LYNX_IOS = "lynx-ios";

    /** Lynx on Android. */
    public static final String LYNX_ANDROID = "lynx-android";
}
