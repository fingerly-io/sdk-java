package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * One {@link Check} per signal group that applies on the event's platform.
 *
 * <p>Each group has its own getter, empty when the event carries no check for
 * that group, which is how a group that does not apply on the platform is
 * told apart. A group the server adds after this SDK was released is kept in
 * {@link #getOther()}, and {@link #asMap()} and {@link #get(String)} cover
 * both.
 *
 * <pre>{@code
 * event.getChecks().flatMap(Checks::getVpn).ifPresent(vpn -> {
 *     if (CheckResult.FOUND.equals(vpn.getResult())) {
 *         // a VPN, with vpn.getConfidence()
 *     } else if (CheckResult.NOT_CHECKED.equals(vpn.getResult())) {
 *         // unknown either way: vpn.getReason() says why
 *     }
 * });
 * }</pre>
 */
public final class Checks {

    @JsonProperty("tor")
    private Check tor;

    @JsonProperty("ios_simulator")
    private Check iosSimulator;

    @JsonProperty("mitm_attack")
    private Check mitmAttack;

    @JsonProperty("frida_detected")
    private Check fridaDetected;

    @JsonProperty("virtual_machine")
    private Check virtualMachine;

    @JsonProperty("remote_control")
    private Check remoteControl;

    @JsonProperty("datacenter_proxy")
    private Check datacenterProxy;

    @JsonProperty("ip_blocklist")
    private Check ipBlocklist;

    @JsonProperty("rooted_device")
    private Check rootedDevice;

    @JsonProperty("bootloader_unlocked")
    private Check bootloaderUnlocked;

    @JsonProperty("jailbroken_device")
    private Check jailbrokenDevice;

    @JsonProperty("android_emulator")
    private Check androidEmulator;

    @JsonProperty("cloned_app")
    private Check clonedApp;

    @JsonProperty("browser_tampering")
    private Check browserTampering;

    @JsonProperty("fingerprint_suppressed")
    private Check fingerprintSuppressed;

    @JsonProperty("identity_obfuscated")
    private Check identityObfuscated;

    @JsonProperty("developer_tools")
    private Check developerTools;

    @JsonProperty("device_farm")
    private Check deviceFarm;

    @JsonProperty("bot")
    private Check bot;

    @JsonProperty("ip_reputation")
    private Check ipReputation;

    @JsonProperty("residential_proxy")
    private Check residentialProxy;

    @JsonProperty("privacy_settings")
    private Check privacySettings;

    @JsonProperty("embedded_web_view")
    private Check embeddedWebView;

    @JsonProperty("high_activity")
    private Check highActivity;

    @JsonProperty("location_spoofing")
    private Check locationSpoofing;

    @JsonProperty("vpn")
    private Check vpn;

    @JsonProperty("incognito_mode")
    private Check incognitoMode;

    @JsonProperty("active_call")
    private Check activeCall;

    @JsonProperty("attestation_missing")
    private Check attestationMissing;

    @JsonProperty("attestation_failed")
    private Check attestationFailed;

    @JsonProperty("device_inconsistent")
    private Check deviceInconsistent;

    @JsonProperty("report_incomplete")
    private Check reportIncomplete;

    @JsonProperty("custom_root_ca")
    private Check customRootCa;

    @JsonProperty("secondary_user_profile")
    private Check secondaryUserProfile;

    @JsonProperty("private_profile")
    private Check privateProfile;

    @JsonProperty("network_anomaly")
    private Check networkAnomaly;

    /** Groups this SDK has no field for, in the order they arrived. */
    private final Map<String, Check> other = new LinkedHashMap<>();

    Checks() {}

    @JsonAnySetter
    private void putOther(String group, Check check) {
        Check complete = Check.complete(check);
        if (complete != null) {
            other.put(group, complete);
        }
    }

    private static Optional<Check> of(Check check) {
        return Optional.ofNullable(Check.complete(check));
    }

    /** {@code tor}: a Tor exit node. */
    public Optional<Check> getTor() {
        return of(tor);
    }

    /** {@code ios_simulator}: an iOS simulator. */
    public Optional<Check> getIosSimulator() {
        return of(iosSimulator);
    }

    /** {@code mitm_attack}: a MITM attack. */
    public Optional<Check> getMitmAttack() {
        return of(mitmAttack);
    }

    /** {@code frida_detected}: Frida detected. */
    public Optional<Check> getFridaDetected() {
        return of(fridaDetected);
    }

    /** {@code virtual_machine}: a virtual machine. */
    public Optional<Check> getVirtualMachine() {
        return of(virtualMachine);
    }

    /** {@code remote_control}: remote control. */
    public Optional<Check> getRemoteControl() {
        return of(remoteControl);
    }

    /** {@code datacenter_proxy}: a datacenter proxy. */
    public Optional<Check> getDatacenterProxy() {
        return of(datacenterProxy);
    }

    /** {@code ip_blocklist}: an address on a blocklist. */
    public Optional<Check> getIpBlocklist() {
        return of(ipBlocklist);
    }

    /** {@code rooted_device}: a rooted device. */
    public Optional<Check> getRootedDevice() {
        return of(rootedDevice);
    }

    /** {@code bootloader_unlocked}: an unlocked bootloader. */
    public Optional<Check> getBootloaderUnlocked() {
        return of(bootloaderUnlocked);
    }

    /** {@code jailbroken_device}: a jailbroken device. */
    public Optional<Check> getJailbrokenDevice() {
        return of(jailbrokenDevice);
    }

    /** {@code android_emulator}: an Android emulator. */
    public Optional<Check> getAndroidEmulator() {
        return of(androidEmulator);
    }

    /** {@code cloned_app}: a cloned app. */
    public Optional<Check> getClonedApp() {
        return of(clonedApp);
    }

    /** {@code browser_tampering}: browser tampering. */
    public Optional<Check> getBrowserTampering() {
        return of(browserTampering);
    }

    /** {@code fingerprint_suppressed}: a suppressed fingerprint. */
    public Optional<Check> getFingerprintSuppressed() {
        return of(fingerprintSuppressed);
    }

    /** {@code identity_obfuscated}: an obfuscated identity. */
    public Optional<Check> getIdentityObfuscated() {
        return of(identityObfuscated);
    }

    /** {@code developer_tools}: developer tools. */
    public Optional<Check> getDeveloperTools() {
        return of(developerTools);
    }

    /** {@code device_farm}: a device farm. */
    public Optional<Check> getDeviceFarm() {
        return of(deviceFarm);
    }

    /** {@code bot}: a bot. */
    public Optional<Check> getBot() {
        return of(bot);
    }

    /** {@code ip_reputation}: the address's reputation. */
    public Optional<Check> getIpReputation() {
        return of(ipReputation);
    }

    /** {@code residential_proxy}: a residential proxy. */
    public Optional<Check> getResidentialProxy() {
        return of(residentialProxy);
    }

    /** {@code privacy_settings}: privacy settings. */
    public Optional<Check> getPrivacySettings() {
        return of(privacySettings);
    }

    /** {@code embedded_web_view}: an in-app web view. */
    public Optional<Check> getEmbeddedWebView() {
        return of(embeddedWebView);
    }

    /** {@code high_activity}: high activity. */
    public Optional<Check> getHighActivity() {
        return of(highActivity);
    }

    /** {@code location_spoofing}: location spoofing. */
    public Optional<Check> getLocationSpoofing() {
        return of(locationSpoofing);
    }

    /** {@code vpn}: a VPN. */
    public Optional<Check> getVpn() {
        return of(vpn);
    }

    /** {@code incognito_mode}: incognito mode. */
    public Optional<Check> getIncognitoMode() {
        return of(incognitoMode);
    }

    /** {@code active_call}: an active call. */
    public Optional<Check> getActiveCall() {
        return of(activeCall);
    }

    /** {@code attestation_missing}: missing attestation. */
    public Optional<Check> getAttestationMissing() {
        return of(attestationMissing);
    }

    /** {@code attestation_failed}: failed attestation. */
    public Optional<Check> getAttestationFailed() {
        return of(attestationFailed);
    }

    /** {@code device_inconsistent}: an inconsistent device. */
    public Optional<Check> getDeviceInconsistent() {
        return of(deviceInconsistent);
    }

    /** {@code report_incomplete}: an incomplete report. */
    public Optional<Check> getReportIncomplete() {
        return of(reportIncomplete);
    }

    /** {@code custom_root_ca}: a custom root CA. */
    public Optional<Check> getCustomRootCa() {
        return of(customRootCa);
    }

    /** {@code secondary_user_profile}: a secondary user profile. */
    public Optional<Check> getSecondaryUserProfile() {
        return of(secondaryUserProfile);
    }

    /** {@code private_profile}: a private profile. */
    public Optional<Check> getPrivateProfile() {
        return of(privateProfile);
    }

    /** {@code network_anomaly}: a network anomaly. */
    public Optional<Check> getNetworkAnomaly() {
        return of(networkAnomaly);
    }

    /**
     * The checks of groups this SDK version has no getter for, keyed by group,
     * so a group the server adds later is not lost. Never null; usually empty.
     */
    public Map<String, Check> getOther() {
        return Collections.unmodifiableMap(other);
    }

    /**
     * Every check on the event, keyed by group (see {@link Signal}): the
     * groups this SDK knows first, then {@link #getOther()}. Never null.
     */
    public Map<String, Check> asMap() {
        Map<String, Check> all = new LinkedHashMap<>();
        put(all, Signal.TOR, tor);
        put(all, Signal.IOS_SIMULATOR, iosSimulator);
        put(all, Signal.MITM_ATTACK, mitmAttack);
        put(all, Signal.FRIDA_DETECTED, fridaDetected);
        put(all, Signal.VIRTUAL_MACHINE, virtualMachine);
        put(all, Signal.REMOTE_CONTROL, remoteControl);
        put(all, Signal.DATACENTER_PROXY, datacenterProxy);
        put(all, Signal.IP_BLOCKLIST, ipBlocklist);
        put(all, Signal.ROOTED_DEVICE, rootedDevice);
        put(all, Signal.BOOTLOADER_UNLOCKED, bootloaderUnlocked);
        put(all, Signal.JAILBROKEN_DEVICE, jailbrokenDevice);
        put(all, Signal.ANDROID_EMULATOR, androidEmulator);
        put(all, Signal.CLONED_APP, clonedApp);
        put(all, Signal.BROWSER_TAMPERING, browserTampering);
        put(all, Signal.FINGERPRINT_SUPPRESSED, fingerprintSuppressed);
        put(all, Signal.IDENTITY_OBFUSCATED, identityObfuscated);
        put(all, Signal.DEVELOPER_TOOLS, developerTools);
        put(all, Signal.DEVICE_FARM, deviceFarm);
        put(all, Signal.BOT, bot);
        put(all, Signal.IP_REPUTATION, ipReputation);
        put(all, Signal.RESIDENTIAL_PROXY, residentialProxy);
        put(all, Signal.PRIVACY_SETTINGS, privacySettings);
        put(all, Signal.EMBEDDED_WEB_VIEW, embeddedWebView);
        put(all, Signal.HIGH_ACTIVITY, highActivity);
        put(all, Signal.LOCATION_SPOOFING, locationSpoofing);
        put(all, Signal.VPN, vpn);
        put(all, Signal.INCOGNITO_MODE, incognitoMode);
        put(all, Signal.ACTIVE_CALL, activeCall);
        put(all, Signal.ATTESTATION_MISSING, attestationMissing);
        put(all, Signal.ATTESTATION_FAILED, attestationFailed);
        put(all, Signal.DEVICE_INCONSISTENT, deviceInconsistent);
        put(all, Signal.REPORT_INCOMPLETE, reportIncomplete);
        put(all, Signal.CUSTOM_ROOT_CA, customRootCa);
        put(all, Signal.SECONDARY_USER_PROFILE, secondaryUserProfile);
        put(all, Signal.PRIVATE_PROFILE, privateProfile);
        put(all, Signal.NETWORK_ANOMALY, networkAnomaly);
        all.putAll(other);
        return Collections.unmodifiableMap(all);
    }

    private static void put(Map<String, Check> all, String group, Check check) {
        Check complete = Check.complete(check);
        if (complete != null) {
            all.put(group, complete);
        }
    }

    /**
     * The check of one group, known to this SDK or not, such as
     * {@code get(Signal.VPN)}. Empty when the event carries none.
     */
    public Optional<Check> get(String group) {
        return Optional.ofNullable(asMap().get(group));
    }

    @Override
    public String toString() {
        return "Checks" + asMap();
    }
}
