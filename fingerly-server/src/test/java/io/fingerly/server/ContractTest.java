package io.fingerly.server;

import static io.fingerly.server.Fixtures.CONTRACT;
import static io.fingerly.server.Fixtures.body;
import static io.fingerly.server.Fixtures.contract;
import static io.fingerly.server.Fixtures.response;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/**
 * Server-owned fixtures: the SDK must read exactly what the API sends.
 *
 * <p>The vendored snapshot keeps these tests independent of sibling
 * repositories. Refresh it with {@code java tools/SyncContract.java}.
 */
class ContractTest {

    private static FingerlyClient client(FakeApi api) {
        return FingerlyClient.builder()
                .secretKey("fly_sk_development_contract")
                .allowInsecureLoopback(true)
                .endpoint(api.url())
                .build();
    }

    @Test
    void snapshotMatchesItsManifest() throws Exception {
        JsonNode manifest = Json.MAPPER.readTree(
                Files.readAllBytes(CONTRACT.resolve("manifest.json")));
        JsonNode files = manifest.path("files");
        assertTrue(files.size() > 0, "the manifest records no files");

        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        var names = files.fieldNames();
        while (names.hasNext()) {
            String name = names.next();
            byte[] content = Files.readAllBytes(CONTRACT.resolve(name));
            StringBuilder hex = new StringBuilder();
            for (byte b : sha256.digest(content)) {
                hex.append(String.format("%02x", b));
            }
            assertEquals(files.path(name).asText(), hex.toString(),
                    name + " is stale; run tools/SyncContract.java");
            sha256.reset();
        }
    }

    @Test
    void fixturesAreTheGroupedShape() {
        assertEquals(2, contract().path("schema").asInt());
    }

    /** Every response fixture, read the way its schema is read. */
    @TestFactory
    List<DynamicTest> readsEveryResponseFixture() {
        List<DynamicTest> tests = new ArrayList<>();
        for (JsonNode fixture : contract().path("responses")) {
            String name = fixture.path("name").asText();
            tests.add(DynamicTest.dynamicTest(name, () -> readFixture(fixture)));
        }
        assertTrue(tests.size() >= 30, "fixtures.json lists too few responses");
        return tests;
    }

    private void readFixture(JsonNode fixture) throws IOException {
        JsonNode want = fixture.path("body");
        int status = fixture.path("status").asInt();
        String schema = fixture.path("schema").asText();
        switch (schema) {
            case "EventReadOut":
                try (FakeApi api = FakeApi.json(status, want.toString())) {
                    EventRead read = client(api).events().get("id");
                    assertEvent(want.path("event"), read.getEvent());
                    assertEquals(want.path("has_document").asBoolean(), read.hasDocument());
                    assertTime(want.path("consumed_at"), read.getConsumedAt());
                    if (want.path("document").isNull()) {
                        assertNull(read.getDocument());
                    } else {
                        assertEquals(want.path("document"), read.getDocument());
                    }
                    assertEquals(want, read.getRaw());
                    assertEquals(want.path("event"), read.getEvent().getRaw());
                }
                break;
            case "EventListOut":
                try (FakeApi api = FakeApi.json(status, want.toString())) {
                    EventList list = client(api).events().list();
                    assertEquals(want.path("page").asInt(), list.getPage());
                    assertEquals(want.path("page_size").asInt(), list.getPageSize());
                    assertEquals(want.path("rows").size(), list.getRows().size());
                    for (int i = 0; i < list.getRows().size(); i++) {
                        assertEvent(want.path("rows").get(i), list.getRows().get(i));
                        assertEquals(want.path("rows").get(i), list.getRows().get(i).getRaw());
                    }
                }
                break;
            case "EventObject":
                assertEvent(want, EventObject.from(want, null));
                break;
            case "WebhookEnvelope":
                assertWebhook(want, Webhooks.parse(want.toString().getBytes(StandardCharsets.UTF_8)));
                break;
            case "IdentifyBackendOut":
                // A server SDK does not call identify, but the backend answer
                // carries the same event object, or null on a replay.
                assertTrue(want.has("event"));
                if (!want.path("event").isNull()) {
                    assertEvent(want.path("event"), EventObject.from(want.path("event"), null));
                }
                break;
            case "IdentifyOut":
            case "IdentifyLegacyFlat":
                // The client contract is the browser's and the app's answer,
                // not an event object, and must not pass for one.
                assertThrows(FingerlyException.class, () -> EventObject.from(want, null));
                break;
            case "AgentSightingsOut":
                readsTheAgentSightings(fixture);
                break;
            case "ErrorResponse":
                try (FakeApi api = FakeApi.json(status, want.toString())) {
                    FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                            () -> client(api).events().get("id"));
                    assertEquals(status, failure.getStatus());
                    assertEquals(want.path("error").path("code").asText(), failure.getCode());
                    assertEquals(want.path("request_id").asText(), failure.getRequestId());
                }
                break;
            default:
                throw new AssertionError("no reader for fixture schema " + schema);
        }
    }

    /** Asserts every key of an event object against its getter. */
    static void assertEvent(JsonNode want, EventObject got) {
        assertEquals(want.path("request_id").asText(), got.getRequestId());
        assertEquals(want.path("project_id").asText(), got.getProjectId());
        assertEquals(Json.rfc3339(want.path("occurred_at").asText()), got.getOccurredAt());
        assertEquals(want.path("environment").asText(), got.getEnvironment());
        assertText(want.path("origin"), got.getOrigin());
        assertText(want.path("tag"), got.getTag());
        assertEquals(want.path("state").asText(), got.getState());
        assertText(want.path("state_reason"), got.getStateReason());

        JsonNode page = want.path("page");
        assertEquals(!page.isNull(), got.getPage().isPresent());
        got.getPage().ifPresent(p -> {
            assertEquals(page.path("host").asText(), p.getHost());
            assertEquals(page.path("path").asText(), p.getPath());
        });

        JsonNode visitor = want.path("visitor");
        EventVisitor v = got.getVisitor();
        assertText(visitor.path("id"), v.getId());
        assertEquals(visitor.path("kind").asText(), v.getKind());
        assertEquals(visitor.path("identifiable").asBoolean(), v.isIdentifiable());
        assertEquals(visitor.path("is_new").asBoolean(), v.isNew());
        assertEquals(visitor.path("confidence").asInt(), v.getConfidence());
        assertTime(visitor.path("first_seen_at"), v.getFirstSeenAt());
        assertTime(visitor.path("last_seen_at"), v.getLastSeenAt());
        JsonNode ai = visitor.path("ai");
        assertEquals(!ai.isNull(), v.getAi().isPresent());
        v.getAi().ifPresent(agent -> {
            assertText(ai.path("id"), agent.getId());
            assertEquals(ai.path("name").asText(), agent.getName());
            assertText(ai.path("provider"), agent.getProvider());
            assertEquals(ai.path("provider_name").asText(), agent.getProviderName());
            assertEquals(ai.path("purpose").asText(), agent.getPurpose());
            assertEquals(ai.path("runtime").asText(), agent.getRuntime());
            assertEquals(ai.path("declared").asBoolean(), agent.isDeclared());
            assertEquals(ai.path("verification").path("method").asText(),
                    agent.getVerification().getMethod());
            assertEquals(ai.path("verification").path("result").asText(),
                    agent.getVerification().getResult());
        });

        JsonNode risk = want.path("risk");
        assertEquals(!risk.isNull(), got.getRisk().isPresent());
        got.getRisk().ifPresent(r -> {
            assertEquals(risk.path("score").asInt(), r.getScore());
            assertEquals(risk.path("level").asText(), r.getLevel());
            assertInteger(risk.path("threshold"), r.getThreshold());
        });

        JsonNode signals = want.path("signals");
        assertEquals(!signals.isNull(), got.getSignals().isPresent());
        got.getSignals().ifPresent(s -> assertSignals(signals, s));

        JsonNode device = want.path("device");
        assertEquals(device.path("platform").asText(), got.getDevice().getPlatform());
        assertText(device.path("kind"), got.getDevice().getKind());
        assertText(device.path("os"), got.getDevice().getOs());
        JsonNode agent = device.path("agent");
        assertEquals(!agent.isNull(), got.getDevice().getAgent().isPresent());
        got.getDevice().getAgent().ifPresent(a -> {
            assertEquals(agent.path("name").asText(), a.getName());
            assertText(agent.path("version"), a.getVersion());
        });

        JsonNode sdk = want.path("sdk");
        assertEquals(sdk.path("platform").asText(), got.getSdk().getPlatform());
        assertEquals(sdk.path("version").asText(), got.getSdk().getVersion());
        assertEquals(sdk.path("key_id").asText(), got.getSdk().getKeyId());

        JsonNode network = want.path("network");
        assertEquals(!network.isNull(), got.getNetwork().isPresent());
        got.getNetwork().ifPresent(n -> {
            assertEquals(network.path("ip_network").asText(), n.getIpNetwork());
            JsonNode asn = network.path("asn");
            assertEquals(!asn.isNull(), n.getAsn().isPresent());
            n.getAsn().ifPresent(a -> {
                assertEquals(asn.path("number").asInt(), a.getNumber());
                assertText(asn.path("name"), a.getName());
            });
            JsonNode location = network.path("location");
            assertEquals(!location.isNull(), n.getLocation().isPresent());
            n.getLocation().ifPresent(l -> {
                assertEquals(location.path("country_code").asText(), l.getCountryCode());
                assertEquals(location.path("country_name").asText(), l.getCountryName());
            });
            assertText(network.path("anonymity"), n.getAnonymity());
        });

        JsonNode velocity = want.path("velocity");
        assertEquals(!velocity.isNull(), got.getVelocity().isPresent());
        got.getVelocity().ifPresent(vel -> {
            assertWindow(velocity.path("minutes_5"), vel.getMinutes5());
            assertWindow(velocity.path("hours_1"), vel.getHours1());
            assertWindow(velocity.path("hours_24"), vel.getHours24());
        });
    }

    private static void assertSignals(JsonNode want, EventSignals got) {
        Set<String> recorded = new HashSet<>();
        Iterator<Map.Entry<String, JsonNode>> groups = want.fields();
        while (groups.hasNext()) {
            Map.Entry<String, JsonNode> group = groups.next();
            Optional<EventSignalGroup> entry = got.get(group.getKey());
            assertEquals(!group.getValue().isNull(), entry.isPresent(), group.getKey());
            if (group.getValue().isNull()) {
                continue;
            }
            recorded.add(group.getKey());
            assertGroup(group.getKey(), group.getValue(), entry.get());
            if (!EventSignals.GROUPS.contains(group.getKey())) {
                assertTrue(got.getOther().containsKey(group.getKey()), group.getKey());
            }
        }
        assertEquals(recorded, got.asMap().keySet());
    }

    private static void assertGroup(String name, JsonNode want, EventSignalGroup got) {
        assertEquals(want.path("result").asText(), got.getResult(), name);
        assertText(want.path("confidence"), got.getConfidence());
        assertEquals(want.path("partial").asBoolean(), got.isPartial(), name);
        assertText(want.path("reason"), got.getReason());
        assertEquals(want.path("fired").size(), got.getFired().size(), name);
        for (int i = 0; i < got.getFired().size(); i++) {
            JsonNode fired = want.path("fired").get(i);
            assertEquals(fired.path("signal").asText(), got.getFired().get(i).getSignal());
            assertEquals(fired.path("weight").asInt(), got.getFired().get(i).getWeight());
            assertText(fired.path("confidence"), got.getFired().get(i).getConfidence());
        }
        // The documented invariant: found exactly when something fired.
        assertEquals(CheckResult.FOUND.equals(got.getResult()), !got.getFired().isEmpty(), name);
    }

    private static void assertWindow(JsonNode want, EventVelocityWindow got) {
        assertInteger(want.path("events"), got.getEvents());
        assertInteger(want.path("ip_events"), got.getIpEvents());
        assertInteger(want.path("distinct_networks"), got.getDistinctNetworks());
        assertInteger(want.path("distinct_countries"), got.getDistinctCountries());
    }

    private static void assertText(JsonNode want, Optional<String> got) {
        assertTrue(want.isNull() || want.isTextual(), "expected a string or null");
        assertEquals(want.isNull() ? Optional.empty() : Optional.of(want.asText()), got);
    }

    private static void assertInteger(JsonNode want, Optional<Integer> got) {
        assertEquals(want.isNull() ? Optional.empty() : Optional.of(want.asInt()), got);
    }

    private static void assertTime(JsonNode want, Optional<Instant> got) {
        assertEquals(want.isNull() ? Optional.empty() : Optional.of(Json.rfc3339(want.asText())), got);
    }

    private static void assertWebhook(JsonNode want, WebhookEvent got) {
        assertEquals(want.path("id").asText(), got.getId());
        assertEquals(want.path("type").asText(), got.getType());
        assertEquals(want.path("version").asInt(), got.getVersion());
        assertEquals(want.path("organization_id").asText(), got.getOrganizationId());
        assertEquals(want.path("environment").asText(), got.getEnvironment());
        assertEquals(Json.rfc3339(want.path("created_at").asText()), got.getCreatedAt());
        assertEquals(want.path("data"), got.getData());
        JsonNode data = want.path("data");
        switch (got.getType()) {
            case WebhookEventType.IDENTIFICATION_COMPLETED:
            case WebhookEventType.VISITOR_SUSPECT:
                assertEvent(data, got.getEvent().orElseThrow());
                assertFalse(got.getRefusal().isPresent());
                break;
            case WebhookEventType.IDENTIFICATION_REFUSED:
                Refusal refusal = got.getRefusal().orElseThrow();
                assertFalse(got.getEvent().isPresent());
                assertEquals(data.path("request_id").asText(), refusal.getRequestId());
                assertEquals(data.path("sdk_key_id").asText(), refusal.getSdkKeyId());
                assertText(data.path("project_id"), refusal.getProjectId());
                assertEquals(data.path("reason").asText(), refusal.getReason());
                assertEquals(data.path("status").asInt(), refusal.getStatus());
                assertInteger(data.path("retry_after_seconds"), refusal.getRetryAfterSeconds());
                assertText(data.path("scope"), refusal.getScope());
                assertEquals(data.path("suppressed").asInt(), refusal.getSuppressed());
                break;
            default:
                throw new AssertionError("no webhook fixture of type " + got.getType());
        }
    }

    private void readsTheAgentSightings(JsonNode fixture) throws IOException {
        JsonNode want = fixture.path("body");
        try (FakeApi api = FakeApi.json(fixture.path("status").asInt(), want.toString())) {
            List<AgentSightingReport> reports = new ArrayList<>();
            for (int i = 0; i < want.path("items").size(); i++) {
                reports.add(AgentSightingReport.builder().clientIp("203.0.113.7").build());
            }
            AgentSightingsResult result = client(api).agents().reportSightings(reports);

            assertEquals(want.path("rules_version").asText(), result.getRulesVersion());
            assertEquals(want.path("items").size(), result.getItems().size());
            for (int i = 0; i < result.getItems().size(); i++) {
                JsonNode item = want.path("items").path(i);
                AgentSighting got = result.getItems().get(i);
                assertEquals(item.path("ttl").asLong(), got.getTtl());
                assertEquals(item.path("visitor_kind").asText(), got.getVisitorKind());
                assertEquals(item.path("agent").isTextual() ? item.path("agent").asText() : null,
                        got.getAgent());
                assertEquals(item.path("ai").isObject(), got.getAi().isPresent());
                assertFalse(got.isUnknown());
            }

            AgentSighting human = result.getItems().get(0);
            assertEquals(VisitorKind.HUMAN, human.getVisitorKind());
            AgentSighting gptBot = result.getItems().get(1);
            assertEquals(VisitorKind.AI_BOT, gptBot.getVisitorKind());
            AiAgent ai = gptBot.getAi().orElseThrow();
            assertEquals(AiAgentId.GPTBOT, ai.getId().orElseThrow());
            assertEquals(AiProvider.OPENAI, ai.getProvider().orElseThrow());
            assertEquals("OpenAI", ai.getProviderName());
            assertEquals(AiPurpose.TRAINING, ai.getPurpose());
            assertEquals(AiRuntime.PROVIDER_CLOUD, ai.getRuntime());
            assertEquals(AiVerificationMethod.IP_LIST, ai.getVerification().getMethod());
            assertEquals(AiVerificationResult.PASS, ai.getVerification().getResult());
            AgentSighting signed = result.getItems().get(3);
            assertEquals(0, signed.getTtl());
            assertEquals(AiVerificationMethod.SIGNATURE, signed.getAi().orElseThrow()
                    .getVerification().getMethod());
            assertEquals(AiAgentId.CHATGPT_AGENT, signed.getAi().orElseThrow().getId().orElseThrow());
            assertEquals(VisitorKind.SEARCH_CRAWLER, result.getItems().get(4).getVisitorKind());
        }
    }

    @Test
    void forwardCompatKeepsTheExtraKeyGroupAndValue() {
        JsonNode want = response("forward_compat").path("body");
        EventObject event = EventObject.from(want, null);

        // An extra key is ignored by the types and kept in the raw object.
        assertEquals("later", event.getRaw().path("future_key").path("added").asText());
        // An extra group lands beside the known ones.
        EventSignals signals = event.getSignals().orElseThrow();
        EventSignalGroup future = signals.getOther().get("future_group");
        assertEquals(CheckResult.FOUND, future.getResult());
        assertEquals("future_signal", future.getFired().get(0).getSignal());
        assertEquals(Optional.of(future), signals.get("future_group"));
        assertEquals(EventSignals.GROUPS.size() + 1, signals.asMap().size());
        // An extra enum value decodes as the raw string.
        assertEquals("future_kind", event.getVisitor().getKind());
        assertFalse(VisitorKind.HUMAN.equals(event.getVisitor().getKind()));
        // A known value next to them still reads as its constant.
        assertEquals(Anonymity.NONE, event.getNetwork().orElseThrow().getAnonymity().orElseThrow());
    }

    @Test
    void readsTheUnidentifiableAgentFixture() {
        EventObject event = EventObject.from(response("event_unidentifiable").path("body"), null);

        assertFalse(event.getVisitor().isIdentifiable());
        assertFalse(event.getVisitor().getId().isPresent());
        assertEquals(VisitorKind.AI_BOT, event.getVisitor().getKind());
        assertTrue(event.getVisitor().getAi().isPresent());
    }

    @Test
    void readsTheUnscoredAndUnavailableFixtures() {
        EventObject unscored = EventObject.from(response("event_unscored").path("body"), null);
        assertFalse(unscored.getRisk().isPresent());
        assertFalse(unscored.getSignals().isPresent());

        EventObject unavailable = EventObject.from(response("event_unavailable").path("body"), null);
        assertEquals(EventState.UNAVAILABLE, unavailable.getState());
        assertEquals(StateReason.IP_DATABASE_NOT_LOADED, unavailable.getStateReason().orElseThrow());
    }

    @Test
    void readsTheInstrumentationGroup() {
        EventObject event = EventObject.from(response("event_stored_old_names").path("body"), null);
        EventSignals signals = event.getSignals().orElseThrow();
        EventSignalGroup group = signals.getInstrumentationDetected().orElseThrow();

        assertEquals(CheckResult.FOUND, group.getResult());
        assertEquals(Signal.INSTRUMENTATION, group.getFired().get(0).getSignal());
        assertTrue(signals.getOther().isEmpty());
    }

    @Test
    void anEventWithoutAKeyIsRefused() {
        for (String key : new String[] {"tag", "risk", "signals", "network", "velocity", "visitor"}) {
            ObjectNode event = body("event_web");
            event.remove(key);
            FingerlyException failure = assertThrows(FingerlyException.class,
                    () -> EventObject.from(event, null), key);
            assertTrue(failure.getMessage().endsWith(": " + key + " is missing"), failure.getMessage());
        }
    }

    @Test
    void aNestedKeyThatIsMissingOrNullIsRefusedByName() {
        ObjectNode missing = body("event_web");
        ((ObjectNode) missing.path("visitor")).remove("identifiable");
        assertTrue(assertThrows(FingerlyException.class, () -> EventObject.from(missing, null))
                .getMessage().endsWith("visitor.identifiable is missing"));

        ObjectNode nulled = body("event_web");
        ((ObjectNode) nulled.path("risk")).putNull("score");
        assertTrue(assertThrows(FingerlyException.class, () -> EventObject.from(nulled, null))
                .getMessage().endsWith("risk.score is null"));

        ObjectNode group = body("event_web");
        ((ObjectNode) group.path("signals")).remove(Signal.VPN);
        assertTrue(assertThrows(FingerlyException.class, () -> EventObject.from(group, null))
                .getMessage().endsWith("signals.vpn is missing"));

        ObjectNode fired = body("event_web");
        ((ObjectNode) fired.path("signals").path(Signal.TOR)).put("fired", "none");
        assertTrue(assertThrows(FingerlyException.class, () -> EventObject.from(fired, null))
                .getMessage().endsWith("signals.tor.fired is not a list"));
    }

    @Test
    void aWrongTypeIsRefusedWithoutQuotingTheValue() {
        ObjectNode event = body("event_web");
        event.put("occurred_at", "secret-looking-text");
        FingerlyException failure = assertThrows(FingerlyException.class,
                () -> EventObject.from(event, null));
        assertTrue(failure.getMessage().endsWith("occurred_at is not an RFC 3339 time"));
        assertFalse(failure.getMessage().contains("secret-looking-text"));
    }

    @Test
    void aWebhookWhoseEventDataIsIncompleteIsRefused() {
        // The signature fixtures carry a cut-down data object: verifiable,
        // but not an event object, so parsing it fails.
        JsonNode fixture = contract().path("webhooks").get(0);
        byte[] payload = fixture.path("payload").asText().getBytes(StandardCharsets.UTF_8);
        assertThrows(FingerlyException.class, () -> Webhooks.parse(payload));
    }

    @TestFactory
    List<DynamicTest> verifiesEveryWebhookFixture() {
        List<DynamicTest> tests = new ArrayList<>();
        for (JsonNode fixture : contract().path("webhooks")) {
            tests.add(DynamicTest.dynamicTest(fixture.path("name").asText(), () -> {
                // Verify each fixture at the instant it was signed.
                Instant signedAt = Instant.ofEpochSecond(fixture.path("timestamp").asLong());
                boolean verified = Webhooks.verify(
                        fixture.path("secret").asText(),
                        fixture.path("payload").asText().getBytes(StandardCharsets.UTF_8),
                        fixture.path("timestamp").asText(),
                        fixture.path("signature").asText(),
                        Webhooks.DEFAULT_TOLERANCE,
                        signedAt);
                assertEquals(fixture.path("valid").asBoolean(), verified);
            }));
        }
        return tests;
    }

    @Test
    void refusesAStaleWebhookFixture() {
        JsonNode fixture = contract().path("webhooks").get(0);
        Instant stale = Instant.ofEpochSecond(fixture.path("timestamp").asLong())
                .plus(Duration.ofSeconds(301));

        assertFalse(Webhooks.verify(
                fixture.path("secret").asText(),
                fixture.path("payload").asText().getBytes(StandardCharsets.UTF_8),
                fixture.path("timestamp").asText(),
                fixture.path("signature").asText(),
                Webhooks.DEFAULT_TOLERANCE,
                stale));
    }

    @Test
    void theContractRetiresTheSupplementRoute() throws IOException {
        JsonNode openapi = Json.MAPPER.readTree(Files.readAllBytes(CONTRACT.resolve("openapi.json")));
        assertTrue(openapi.path("paths").path("/api/v1/events/{request_id}/supplement").isMissingNode());
        assertTrue(openapi.path("components").path("schemas").path("SupplementOut").isMissingNode());
    }
}
