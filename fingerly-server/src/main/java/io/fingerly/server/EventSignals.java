package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every signal group and what it found on an event, one
 * {@link EventSignalGroup} per group.
 *
 * <p>Each group has its own getter. It is empty when the event did not record
 * the group: a group added after the event, or an event recorded before
 * groups were kept. A group the API adds after this SDK was released is kept
 * in {@link #getOther()}, and {@link #asMap()} and {@link #get(String)} cover
 * both.
 *
 * <pre>{@code
 * event.getSignals().flatMap(EventSignals::getVpn).ifPresent(vpn -> {
 *     if (CheckResult.FOUND.equals(vpn.getResult())) {
 *         // a VPN, with vpn.getConfidence() and vpn.getFired()
 *     } else if (CheckResult.NOT_CHECKED.equals(vpn.getResult())) {
 *         // unknown either way: vpn.getReason() says why
 *     }
 * });
 * }</pre>
 */
public final class EventSignals {

    /** The groups this SDK has a getter for, in catalogue order. */
    public static final List<String> GROUPS = Collections.unmodifiableList(Arrays.asList(
            Signal.TOR, Signal.IOS_SIMULATOR, Signal.MITM_ATTACK, Signal.INSTRUMENTATION_DETECTED,
            Signal.VIRTUAL_MACHINE, Signal.REMOTE_CONTROL, Signal.DATACENTER_PROXY, Signal.IP_BLOCKLIST,
            Signal.ROOTED_DEVICE, Signal.BOOTLOADER_UNLOCKED, Signal.JAILBROKEN_DEVICE,
            Signal.ANDROID_EMULATOR, Signal.CLONED_APP, Signal.BROWSER_TAMPERING,
            Signal.FINGERPRINT_SUPPRESSED, Signal.IDENTITY_OBFUSCATED, Signal.DEVELOPER_TOOLS,
            Signal.DEVICE_FARM, Signal.BOT, Signal.IP_REPUTATION, Signal.RESIDENTIAL_PROXY,
            Signal.PRIVACY_SETTINGS, Signal.EMBEDDED_WEB_VIEW, Signal.HIGH_ACTIVITY,
            Signal.LOCATION_SPOOFING, Signal.VPN, Signal.INCOGNITO_MODE, Signal.ACTIVE_CALL,
            Signal.ATTESTATION_MISSING, Signal.ATTESTATION_FAILED, Signal.DEVICE_INCONSISTENT,
            Signal.REPORT_INCOMPLETE, Signal.CUSTOM_ROOT_CA, Signal.SECONDARY_USER_PROFILE,
            Signal.PRIVATE_PROFILE, Signal.NETWORK_ANOMALY));

    @JsonProperty("tor")
    private EventSignalGroup tor;

    @JsonProperty("ios_simulator")
    private EventSignalGroup iosSimulator;

    @JsonProperty("mitm_attack")
    private EventSignalGroup mitmAttack;

    @JsonProperty("instrumentation_detected")
    private EventSignalGroup instrumentationDetected;

    @JsonProperty("virtual_machine")
    private EventSignalGroup virtualMachine;

    @JsonProperty("remote_control")
    private EventSignalGroup remoteControl;

    @JsonProperty("datacenter_proxy")
    private EventSignalGroup datacenterProxy;

    @JsonProperty("ip_blocklist")
    private EventSignalGroup ipBlocklist;

    @JsonProperty("rooted_device")
    private EventSignalGroup rootedDevice;

    @JsonProperty("bootloader_unlocked")
    private EventSignalGroup bootloaderUnlocked;

    @JsonProperty("jailbroken_device")
    private EventSignalGroup jailbrokenDevice;

    @JsonProperty("android_emulator")
    private EventSignalGroup androidEmulator;

    @JsonProperty("cloned_app")
    private EventSignalGroup clonedApp;

    @JsonProperty("browser_tampering")
    private EventSignalGroup browserTampering;

    @JsonProperty("fingerprint_suppressed")
    private EventSignalGroup fingerprintSuppressed;

    @JsonProperty("identity_obfuscated")
    private EventSignalGroup identityObfuscated;

    @JsonProperty("developer_tools")
    private EventSignalGroup developerTools;

    @JsonProperty("device_farm")
    private EventSignalGroup deviceFarm;

    @JsonProperty("bot")
    private EventSignalGroup bot;

    @JsonProperty("ip_reputation")
    private EventSignalGroup ipReputation;

    @JsonProperty("residential_proxy")
    private EventSignalGroup residentialProxy;

    @JsonProperty("privacy_settings")
    private EventSignalGroup privacySettings;

    @JsonProperty("embedded_web_view")
    private EventSignalGroup embeddedWebView;

    @JsonProperty("high_activity")
    private EventSignalGroup highActivity;

    @JsonProperty("location_spoofing")
    private EventSignalGroup locationSpoofing;

    @JsonProperty("vpn")
    private EventSignalGroup vpn;

    @JsonProperty("incognito_mode")
    private EventSignalGroup incognitoMode;

    @JsonProperty("active_call")
    private EventSignalGroup activeCall;

    @JsonProperty("attestation_missing")
    private EventSignalGroup attestationMissing;

    @JsonProperty("attestation_failed")
    private EventSignalGroup attestationFailed;

    @JsonProperty("device_inconsistent")
    private EventSignalGroup deviceInconsistent;

    @JsonProperty("report_incomplete")
    private EventSignalGroup reportIncomplete;

    @JsonProperty("custom_root_ca")
    private EventSignalGroup customRootCa;

    @JsonProperty("secondary_user_profile")
    private EventSignalGroup secondaryUserProfile;

    @JsonProperty("private_profile")
    private EventSignalGroup privateProfile;

    @JsonProperty("network_anomaly")
    private EventSignalGroup networkAnomaly;

    /** Recorded groups this SDK has no field for, in the order they arrived. */
    private final Map<String, EventSignalGroup> other = new LinkedHashMap<>();

    EventSignals() {}

    /**
     * Every group this SDK knows is a key; every value, a group added later
     * included, is null or a group entry.
     */
    static void check(Shape shape) {
        shape.entries(GROUPS, EventSignalGroup::check);
    }

    @JsonAnySetter
    private void putOther(String group, EventSignalGroup entry) {
        if (entry != null) {
            other.put(group, entry);
        }
    }

    /** {@code tor}: a Tor exit node. */
    public Optional<EventSignalGroup> getTor() {
        return Optional.ofNullable(tor);
    }

    /** {@code ios_simulator}: an iOS simulator. */
    public Optional<EventSignalGroup> getIosSimulator() {
        return Optional.ofNullable(iosSimulator);
    }

    /** {@code mitm_attack}: a MITM attack. */
    public Optional<EventSignalGroup> getMitmAttack() {
        return Optional.ofNullable(mitmAttack);
    }

    /** {@code instrumentation_detected}: an instrumentation toolkit attached to the app. */
    public Optional<EventSignalGroup> getInstrumentationDetected() {
        return Optional.ofNullable(instrumentationDetected);
    }

    /** {@code virtual_machine}: a virtual machine. */
    public Optional<EventSignalGroup> getVirtualMachine() {
        return Optional.ofNullable(virtualMachine);
    }

    /** {@code remote_control}: remote control. */
    public Optional<EventSignalGroup> getRemoteControl() {
        return Optional.ofNullable(remoteControl);
    }

    /** {@code datacenter_proxy}: a datacenter proxy. */
    public Optional<EventSignalGroup> getDatacenterProxy() {
        return Optional.ofNullable(datacenterProxy);
    }

    /** {@code ip_blocklist}: an address on a blocklist. */
    public Optional<EventSignalGroup> getIpBlocklist() {
        return Optional.ofNullable(ipBlocklist);
    }

    /** {@code rooted_device}: a rooted device. */
    public Optional<EventSignalGroup> getRootedDevice() {
        return Optional.ofNullable(rootedDevice);
    }

    /** {@code bootloader_unlocked}: an unlocked bootloader. */
    public Optional<EventSignalGroup> getBootloaderUnlocked() {
        return Optional.ofNullable(bootloaderUnlocked);
    }

    /** {@code jailbroken_device}: a jailbroken device. */
    public Optional<EventSignalGroup> getJailbrokenDevice() {
        return Optional.ofNullable(jailbrokenDevice);
    }

    /** {@code android_emulator}: an Android emulator. */
    public Optional<EventSignalGroup> getAndroidEmulator() {
        return Optional.ofNullable(androidEmulator);
    }

    /** {@code cloned_app}: a cloned app. */
    public Optional<EventSignalGroup> getClonedApp() {
        return Optional.ofNullable(clonedApp);
    }

    /** {@code browser_tampering}: browser tampering. */
    public Optional<EventSignalGroup> getBrowserTampering() {
        return Optional.ofNullable(browserTampering);
    }

    /** {@code fingerprint_suppressed}: a suppressed fingerprint. */
    public Optional<EventSignalGroup> getFingerprintSuppressed() {
        return Optional.ofNullable(fingerprintSuppressed);
    }

    /** {@code identity_obfuscated}: an obfuscated identity. */
    public Optional<EventSignalGroup> getIdentityObfuscated() {
        return Optional.ofNullable(identityObfuscated);
    }

    /** {@code developer_tools}: developer tools. */
    public Optional<EventSignalGroup> getDeveloperTools() {
        return Optional.ofNullable(developerTools);
    }

    /** {@code device_farm}: a device farm. */
    public Optional<EventSignalGroup> getDeviceFarm() {
        return Optional.ofNullable(deviceFarm);
    }

    /** {@code bot}: a bot. */
    public Optional<EventSignalGroup> getBot() {
        return Optional.ofNullable(bot);
    }

    /** {@code ip_reputation}: the address's reputation. */
    public Optional<EventSignalGroup> getIpReputation() {
        return Optional.ofNullable(ipReputation);
    }

    /** {@code residential_proxy}: a residential proxy. */
    public Optional<EventSignalGroup> getResidentialProxy() {
        return Optional.ofNullable(residentialProxy);
    }

    /** {@code privacy_settings}: privacy settings. */
    public Optional<EventSignalGroup> getPrivacySettings() {
        return Optional.ofNullable(privacySettings);
    }

    /** {@code embedded_web_view}: an in-app web view. */
    public Optional<EventSignalGroup> getEmbeddedWebView() {
        return Optional.ofNullable(embeddedWebView);
    }

    /** {@code high_activity}: high activity. */
    public Optional<EventSignalGroup> getHighActivity() {
        return Optional.ofNullable(highActivity);
    }

    /** {@code location_spoofing}: location spoofing. */
    public Optional<EventSignalGroup> getLocationSpoofing() {
        return Optional.ofNullable(locationSpoofing);
    }

    /** {@code vpn}: a VPN. */
    public Optional<EventSignalGroup> getVpn() {
        return Optional.ofNullable(vpn);
    }

    /** {@code incognito_mode}: incognito mode. */
    public Optional<EventSignalGroup> getIncognitoMode() {
        return Optional.ofNullable(incognitoMode);
    }

    /** {@code active_call}: an active call. */
    public Optional<EventSignalGroup> getActiveCall() {
        return Optional.ofNullable(activeCall);
    }

    /** {@code attestation_missing}: missing attestation. */
    public Optional<EventSignalGroup> getAttestationMissing() {
        return Optional.ofNullable(attestationMissing);
    }

    /** {@code attestation_failed}: failed attestation. */
    public Optional<EventSignalGroup> getAttestationFailed() {
        return Optional.ofNullable(attestationFailed);
    }

    /** {@code device_inconsistent}: an inconsistent device. */
    public Optional<EventSignalGroup> getDeviceInconsistent() {
        return Optional.ofNullable(deviceInconsistent);
    }

    /** {@code report_incomplete}: an incomplete report. */
    public Optional<EventSignalGroup> getReportIncomplete() {
        return Optional.ofNullable(reportIncomplete);
    }

    /** {@code custom_root_ca}: a custom root CA. */
    public Optional<EventSignalGroup> getCustomRootCa() {
        return Optional.ofNullable(customRootCa);
    }

    /** {@code secondary_user_profile}: a secondary user profile. */
    public Optional<EventSignalGroup> getSecondaryUserProfile() {
        return Optional.ofNullable(secondaryUserProfile);
    }

    /** {@code private_profile}: a private profile. */
    public Optional<EventSignalGroup> getPrivateProfile() {
        return Optional.ofNullable(privateProfile);
    }

    /** {@code network_anomaly}: a network anomaly. */
    public Optional<EventSignalGroup> getNetworkAnomaly() {
        return Optional.ofNullable(networkAnomaly);
    }

    /**
     * Recorded groups this SDK has no getter for, added by the API after this
     * release, in the order they arrived. Never null; usually empty.
     */
    public Map<String, EventSignalGroup> getOther() {
        return Collections.unmodifiableMap(other);
    }

    /**
     * Every recorded group by name: the known groups in catalogue order, then
     * {@link #getOther()}. A group the event did not record is left out.
     */
    public Map<String, EventSignalGroup> asMap() {
        Map<String, EventSignalGroup> all = new LinkedHashMap<>();
        all.put(Signal.TOR, tor);
        all.put(Signal.IOS_SIMULATOR, iosSimulator);
        all.put(Signal.MITM_ATTACK, mitmAttack);
        all.put(Signal.INSTRUMENTATION_DETECTED, instrumentationDetected);
        all.put(Signal.VIRTUAL_MACHINE, virtualMachine);
        all.put(Signal.REMOTE_CONTROL, remoteControl);
        all.put(Signal.DATACENTER_PROXY, datacenterProxy);
        all.put(Signal.IP_BLOCKLIST, ipBlocklist);
        all.put(Signal.ROOTED_DEVICE, rootedDevice);
        all.put(Signal.BOOTLOADER_UNLOCKED, bootloaderUnlocked);
        all.put(Signal.JAILBROKEN_DEVICE, jailbrokenDevice);
        all.put(Signal.ANDROID_EMULATOR, androidEmulator);
        all.put(Signal.CLONED_APP, clonedApp);
        all.put(Signal.BROWSER_TAMPERING, browserTampering);
        all.put(Signal.FINGERPRINT_SUPPRESSED, fingerprintSuppressed);
        all.put(Signal.IDENTITY_OBFUSCATED, identityObfuscated);
        all.put(Signal.DEVELOPER_TOOLS, developerTools);
        all.put(Signal.DEVICE_FARM, deviceFarm);
        all.put(Signal.BOT, bot);
        all.put(Signal.IP_REPUTATION, ipReputation);
        all.put(Signal.RESIDENTIAL_PROXY, residentialProxy);
        all.put(Signal.PRIVACY_SETTINGS, privacySettings);
        all.put(Signal.EMBEDDED_WEB_VIEW, embeddedWebView);
        all.put(Signal.HIGH_ACTIVITY, highActivity);
        all.put(Signal.LOCATION_SPOOFING, locationSpoofing);
        all.put(Signal.VPN, vpn);
        all.put(Signal.INCOGNITO_MODE, incognitoMode);
        all.put(Signal.ACTIVE_CALL, activeCall);
        all.put(Signal.ATTESTATION_MISSING, attestationMissing);
        all.put(Signal.ATTESTATION_FAILED, attestationFailed);
        all.put(Signal.DEVICE_INCONSISTENT, deviceInconsistent);
        all.put(Signal.REPORT_INCOMPLETE, reportIncomplete);
        all.put(Signal.CUSTOM_ROOT_CA, customRootCa);
        all.put(Signal.SECONDARY_USER_PROFILE, secondaryUserProfile);
        all.put(Signal.PRIVATE_PROFILE, privateProfile);
        all.put(Signal.NETWORK_ANOMALY, networkAnomaly);
        all.values().removeIf(entry -> entry == null);
        all.putAll(other);
        return Collections.unmodifiableMap(all);
    }

    /** One group by name, known or added later. Empty when the event did not record it. */
    public Optional<EventSignalGroup> get(String group) {
        return Optional.ofNullable(asMap().get(group));
    }

    @Override
    public String toString() {
        return "EventSignals" + asMap();
    }
}
