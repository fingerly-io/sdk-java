package io.fingerly.server;

import static io.fingerly.server.Fixtures.REQUEST_ID;
import static io.fingerly.server.Fixtures.SECRET_KEY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Pins every named constant to the exact string the server sends.
 *
 * <p>The expected lists are copied from the server's own definitions (the risk
 * signal catalogue and its groups, the suspect level bands, the attestation
 * report, the webhook event types). A constant added here without a server
 * value, or a server value missing here, fails.
 */
class ConstantsTest {

    /** Every detector the server's risk catalogue defines. */
    private static final List<String> SERVER_DETECTORS = Arrays.asList(
            "high_activity", "tampering", "device_farm", "developer_tools", "geo_mismatch",
            "device_inconsistent", "tor", "proxy", "residential_proxy",
            "residential_proxy_low_confidence", "residential_proxy_medium_confidence",
            "residential_proxy_high_confidence", "vpn_public", "vpn_relay",
            "vpn_mobile", "vpn_os_mismatch", "vpn_low_confidence", "vpn_medium_confidence",
            "vpn_high_confidence", "ip_blocklist_email_spam", "ip_blocklist_attack_source",
            "ip_abuser", "datacenter_ip", "bogon_ip", "anycast_ip", "incognito", "private_recurrence", "bad_bot",
            "ai_spoofed", "automation", "fetch_metadata_missing", "web_ticket_missing", "web_ticket_invalid",
            "antidetect_browser", "virtual_machine", "fingerprint_suppressed", "identity_obfuscated", "privacy_settings",
            "embedded_web_view", "remote_control", "emulator", "root_apps", "bootloader_unlocked", "app_cloner",
            "jailbreak", "simulator", "instrumentation", "mitm_attack", "active_call", "attestation_missing",
            "attestation_downgrade", "repeated_reinstall", "device_activity_high",
            "device_activity_very_high", "play_device_integrity_failed", "play_app_unrecognized",
            "attestation_failed", "report_incomplete", "probe_errors", "custom_root_ca",
            "secondary_user_profile", "private_profile");

    /** Every group the server reports stored event triggers under. */
    private static final List<String> SERVER_GROUPS = Arrays.asList(
            "tor", "datacenter_proxy", "residential_proxy", "vpn", "ip_blocklist", "ip_reputation",
            "network_anomaly", "location_spoofing", "ios_simulator", "android_emulator",
            "virtual_machine", "jailbroken_device", "rooted_device", "bootloader_unlocked", "cloned_app", "device_farm",
            "mitm_attack", "instrumentation_detected", "browser_tampering", "fingerprint_suppressed",
            "identity_obfuscated", "developer_tools", "remote_control", "bot", "high_activity", "incognito_mode",
            "privacy_settings", "embedded_web_view", "active_call", "attestation_missing",
            "attestation_failed", "device_inconsistent", "report_incomplete", "custom_root_ca",
            "secondary_user_profile", "private_profile");

    /** Every agent identifier in the server's catalogue, in its order. */
    private static final String[] SERVER_AI_AGENT_IDS = {
        "gptbot", "oai-searchbot", "chatgpt-user", "chatgpt-agent", "claude-agent", "claude-user",
        "claude-searchbot", "claudebot", "claude-web", "anthropic-ai", "google-agent",
        "google-notebooklm", "gemini-deep-research", "google-cloudvertexbot", "perplexity-user",
        "perplexitybot", "meta-externalfetcher", "meta-externalagent", "meta-webindexer", "amzn-user",
        "amzn-searchbot", "amazonbot", "mistralai-user", "duckassistbot", "bytespider", "ccbot",
        "youbot", "diffbot", "cohere-ai", "timpibot", "omgili", "imagesiftbot", "ai2bot", "browserbase",
        "anchor-browser",
    };

    /** Every provider identifier in the server's catalogue, in its order. */
    private static final String[] SERVER_AI_PROVIDERS = {
        "openai", "anthropic", "google", "perplexity", "meta", "amazon", "mistral-ai", "duckduckgo",
        "bytedance", "common-crawl", "you-com", "diffbot", "cohere", "timpi", "webz-io", "imagesift",
        "allen-institute-for-ai", "browserbase", "anchor-browser",
    };

    private static final Path CONTRACT =
            Path.of(System.getProperty("fingerly.contract.dir", "../contract"));

    /** The enum the contract declares on one property of {@code AIAgentOut}. */
    private static List<String> aiAgentOutEnum(String property) throws IOException {
        JsonNode values = Json.MAPPER.readTree(Files.readAllBytes(CONTRACT.resolve("openapi.json")))
                .path("components").path("schemas").path("AIAgentOut").path("properties")
                .path(property).path("enum");
        assertTrue(values.isArray() && values.size() > 0, "AIAgentOut." + property + " declares no enum");
        List<String> out = new ArrayList<>();
        values.forEach(value -> out.add(value.asText()));
        return out;
    }

    /** Reads a constants class as name to value, failing on anything that is not a String constant. */
    private static Map<String, String> constants(Class<?> type) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Field field : type.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (field.isSynthetic()) {
                continue;
            }
            assertTrue(Modifier.isPublic(modifiers) && Modifier.isStatic(modifiers)
                    && Modifier.isFinal(modifiers) && field.getType() == String.class,
                    type.getSimpleName() + "." + field.getName() + " is not a public String constant");
            try {
                out.put(field.getName(), (String) field.get(null));
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
        }
        return out;
    }

    /** Asserts each constant is named after its value and the values are exactly the expected ones. */
    private static void assertConstants(Class<?> type, String... expected) {
        Map<String, String> constants = constants(type);
        assertEquals(new HashSet<>(Arrays.asList(expected)), new HashSet<>(constants.values()),
                type.getSimpleName());
        assertEquals(expected.length, constants.size(), type.getSimpleName() + " has a duplicate");
        constants.forEach((name, value) -> {
            String derived = value.isEmpty() ? "OK" : value.toUpperCase(Locale.ROOT)
                    .replaceAll("[. -]", "_");
            assertEquals(derived, name, type.getSimpleName() + "." + name);
        });
    }

    @Test
    void signalCoversEveryServerDetectorAndGroup() {
        Set<String> expected = new HashSet<>(SERVER_DETECTORS);
        expected.addAll(SERVER_GROUPS);
        assertEquals(77, expected.size());
        assertConstants(Signal.class, expected.toArray(new String[0]));
    }

    /** The enum the contract declares on one property of one schema. */
    private static Set<String> contractEnum(String schema, String property) throws IOException {
        JsonNode values = Json.MAPPER.readTree(Files.readAllBytes(CONTRACT.resolve("openapi.json")))
                .path("components").path("schemas").path(schema).path("properties")
                .path(property).path("enum");
        assertTrue(values.isArray() && values.size() > 0, schema + "." + property + " declares no enum");
        Set<String> out = new HashSet<>();
        // A nullable enum lists null among its values; null is no constant.
        values.forEach(value -> {
            if (!value.isNull()) {
                out.add(value.asText());
            }
        });
        return out;
    }

    private static Set<String> values(Class<?> type) {
        return new HashSet<>(constants(type).values());
    }

    @Test
    void signalGroupConstantsMatchTheContract() throws IOException {
        assertEquals(contractEnum("EventSignalGroup", "result"), values(CheckResult.class));
        assertEquals(contractEnum("EventSignalGroup", "reason"), values(CheckReason.class));
        assertEquals(contractEnum("EventSignalGroup", "confidence"), values(Confidence.class));
        assertEquals(contractEnum("EventFiredSignal", "confidence"), values(Confidence.class));
        assertEquals(contractEnum("SignalGroupOut", "key"), new HashSet<>(SERVER_GROUPS));
        assertEquals(new HashSet<>(EventSignals.GROUPS), new HashSet<>(SERVER_GROUPS));
        assertEquals(contractEnum("SignalMemberOut", "signal"), new HashSet<>(SERVER_DETECTORS));
        Set<String> signals = values(Signal.class);
        for (String signal : contractEnum("EventFiredSignal", "signal")) {
            assertTrue(signals.contains(signal), "no Signal constant for " + signal);
        }
    }

    @Test
    void eventObjectConstantsMatchTheContract() throws IOException {
        assertEquals(contractEnum("EventObject", "state_reason"), values(StateReason.class));
        assertEquals(contractEnum("EventObject", "environment"), values(Environment.class));
        assertEquals(contractEnum("EventNetwork", "anonymity"), values(Anonymity.class));
        assertEquals(contractEnum("EventDevice", "platform"), values(Platform.class));
        assertEquals(contractEnum("EventDevice", "kind"), values(DeviceKind.class));
        assertEquals(contractEnum("EventDevice", "os"), values(OperatingSystem.class));
        assertEquals(contractEnum("EventSDK", "platform"), values(SdkPlatform.class));
        assertEquals(contractEnum("EventRisk", "level"), values(SuspectLevel.class));
        assertEquals(contractEnum("EventAI", "purpose"), values(AiPurpose.class));
        assertEquals(contractEnum("EventAI", "runtime"), values(AiRuntime.class));
        assertEquals(contractEnum("EventAIVerification", "method"), values(AiVerificationMethod.class));
        assertEquals(contractEnum("EventAIVerification", "result"), values(AiVerificationResult.class));
        assertEquals(contractEnum("EventAI", "id"), values(AiAgentId.class));
        assertEquals(contractEnum("EventAI", "provider"), values(AiProvider.class));
        // The constants also name values outside the event object: pending
        // is a read error, unknown a sighting's kind, and expired or revoked
        // keys refuse before any webhook.
        assertTrue(values(EventState.class).containsAll(contractEnum("EventObject", "state")));
        assertTrue(values(VisitorKind.class).containsAll(contractEnum("EventVisitor", "kind")));
        assertTrue(values(RefusalReason.class).containsAll(contractEnum("Refusal", "reason")));
    }

    @Test
    void serverGroupsMatchTheGroupsFixture() throws IOException {
        Set<String> fixture = new HashSet<>();
        Json.MAPPER.readTree(Files.readAllBytes(CONTRACT.resolve("fixtures.json")))
                .path("groups").forEach(group -> fixture.add(group.asText()));
        assertEquals(fixture, new HashSet<>(SERVER_GROUPS));
    }

    @Test
    void closedSetsMatchTheServer() {
        assertConstants(SuspectLevel.class, "low", "medium", "high");
        assertConstants(Confidence.class, "low", "medium", "high");
        assertConstants(CheckResult.class, "found", "not_found", "not_checked");
        assertConstants(CheckReason.class, "no_history", "learning", "not_in_report", "not_supported");
        assertConstants(AttestationState.class, "attested", "not_attested", "failed");
        assertConstants(AttestationStatus.class,
                "verified", "indeterminate", "invalid", "absent", "unconfigured");
        assertConstants(AttestSkippedReason.class, "not_offered", "unsupported",
                "challenge_unavailable", "key_error", "timeout", "backoff", "install_unavailable");
        assertConstants(VerifyReason.class, "", "not_found", "too_old", "tag_mismatch",
                "unidentifiable", "unscored", "already_consumed");
        assertConstants(WebhookEventType.class, "identification.completed",
                "identification.refused", "visitor.suspect", "billing.status_changed",
                "usage.daily_settled", "webhook.test");
        assertConstants(WebhookEnvironment.class, "live", "test");
        assertConstants(EventState.class, "pending", "enriched", "unavailable");
        assertConstants(Environment.class, "production", "staging", "development");
        assertConstants(Platform.class, "web", "android", "ios");
        assertConstants(Anonymity.class, "tor", "relay", "vpn", "proxy", "hosting", "none");
        assertConstants(StateReason.class, "no-ip-database", "client-address-unusable",
                "ip-database-not-loaded", "ip-database-record-unreadable", "no-enricher-configured",
                "unknown");
        assertConstants(DeviceKind.class, "desktop", "mobile", "tablet", "server");
        assertConstants(Browser.class,
                "Brave", "Chrome", "DuckDuckGo", "Edge", "Firefox", "Opera", "Safari", "Samsung Internet",
                "Tor Browser", "Vivaldi", "Yandex Browser");
        assertConstants(OperatingSystem.class, "Android", "ChromeOS", "iOS", "Linux", "macOS", "Windows");
        assertConstants(SdkPlatform.class,
                "web", "ios", "android", "react-native-ios", "react-native-android", "flutter-ios",
                "flutter-android", "lynx-ios", "lynx-android");
        assertConstants(RiskSource.class, "key", "organization", "default");
        assertConstants(RefusalReason.class,
                "expired_key", "revoked_key", "origin_not_allowed", "secret_key_in_app",
                "app_not_configured", "app_not_allowed", "organization_suspended", "billing_blocked",
                "no_credit", "rate_limited");
        assertConstants(RateLimitScope.class,
                "key", "organization", "organization_nonproduction", "organization_reserve",
                "project_share", "address", "daily");
        assertConstants(BillingStatus.class, "free", "active", "past_due", "blocked");
        assertConstants(VisitorKind.class, "human", "ai_bot", "automation", "search_crawler", "unknown");
        assertConstants(AiPurpose.class, "training", "search", "user_fetch", "agent");
        assertConstants(AiRuntime.class, "provider_cloud", "hosted_browser", "user_device");
        assertConstants(AiVerificationMethod.class, "signature", "ip_list", "reverse_dns", "none");
        assertConstants(AiVerificationResult.class, "pass", "fail", "not_attempted");
        assertConstants(AiAgentId.class, SERVER_AI_AGENT_IDS);
        assertConstants(AiProvider.class, SERVER_AI_PROVIDERS);
    }

    @Test
    void aiIdentifiersMatchTheContract() throws IOException {
        assertEquals(35, SERVER_AI_AGENT_IDS.length);
        assertEquals(19, SERVER_AI_PROVIDERS.length);
        assertEquals(aiAgentOutEnum("id"), Arrays.asList(SERVER_AI_AGENT_IDS));
        assertEquals(aiAgentOutEnum("provider"), Arrays.asList(SERVER_AI_PROVIDERS));
        assertEquals(new HashSet<>(aiAgentOutEnum("id")),
                new HashSet<>(constants(AiAgentId.class).values()));
        assertEquals(new HashSet<>(aiAgentOutEnum("provider")),
                new HashSet<>(constants(AiProvider.class).values()));
    }

    @Test
    void existingConstantsAreTheSameStrings() {
        assertEquals(VerifyReason.NOT_FOUND, VerifyResult.REASON_NOT_FOUND);
        assertEquals(VerifyReason.ALREADY_CONSUMED, VerifyResult.REASON_ALREADY_CONSUMED);
    }

    /** Compile-time constants, so they work as switch labels. */
    private static String route(String level) {
        switch (level) {
            case SuspectLevel.HIGH:
                return "review";
            case SuspectLevel.MEDIUM:
            case SuspectLevel.LOW:
                return "allow";
            default:
                return "unknown";
        }
    }

    @Test
    void unknownServerValuesStillDecode() throws IOException {
        String body = Fixtures.event(event -> {
            Fixtures.at(event, "risk").put("score", 90).put("level", "severe");
            Fixtures.at(event, "network").put("anonymity", "mesh");
            Fixtures.at(Fixtures.at(event, "signals"), Signal.FINGERPRINT_SUPPRESSED)
                    .put("result", CheckResult.FOUND).put("confidence", "certain")
                    .putArray("fired").addObject().put("signal", "a_signal_from_the_future")
                    .put("weight", 9).put("confidence", "certain");
        });
        try (FakeApi api = FakeApi.json(200, body)) {
            EventObject event = FingerlyClient.builder().secretKey(SECRET_KEY).allowInsecureLoopback(true)
                    .endpoint(api.url()).build().events().get(REQUEST_ID).getEvent();

            EventRisk risk = event.getRisk().orElseThrow();
            assertEquals("severe", risk.getLevel());
            assertEquals("unknown", route(risk.getLevel()));
            assertFalse(SuspectLevel.HIGH.equals(risk.getLevel()));
            assertEquals("mesh", event.getNetwork().orElseThrow().getAnonymity().orElseThrow());
            assertEquals(EventState.ENRICHED, event.getState());
            EventSignalGroup group = event.getSignals().orElseThrow().getFingerprintSuppressed().orElseThrow();
            assertEquals("certain", group.getConfidence().orElseThrow());
            assertEquals("a_signal_from_the_future", group.getFired().get(0).getSignal());
        }
    }

    @Test
    void unknownWebhookTypeStillParses() {
        byte[] body = ("{\"id\":\"evt\",\"type\":\"something.new\",\"version\":1,"
                + "\"organization_id\":\"org\",\"environment\":\"live\","
                + "\"created_at\":\"2026-09-16T09:41:12Z\",\"data\":{}}")
                .getBytes(StandardCharsets.UTF_8);

        WebhookEvent event = Webhooks.parse(body);

        assertEquals("something.new", event.getType());
        assertEquals(WebhookEnvironment.LIVE, event.getEnvironment());
        assertFalse(WebhookEventType.VISITOR_SUSPECT.equals(event.getType()));
    }
}
