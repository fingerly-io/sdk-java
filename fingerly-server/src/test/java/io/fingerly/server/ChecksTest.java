package io.fingerly.server;

import static io.fingerly.server.Fixtures.REQUEST_ID;
import static io.fingerly.server.Fixtures.SECRET_KEY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Per-group checks, visitor times and velocity counts, read the way the server sends them. */
class ChecksTest {

    private static final Path CONTRACT =
            Path.of(System.getProperty("fingerly.contract.dir", "../contract"));

    private static JsonNode fixtures() throws IOException {
        return Json.MAPPER.readTree(Files.readAllBytes(CONTRACT.resolve("fixtures.json")));
    }

    /** The server's group catalogue, in its order. */
    private static List<String> groups() throws IOException {
        List<String> out = new ArrayList<>();
        fixtures().path("groups").forEach(group -> out.add(group.asText()));
        assertEquals(36, out.size(), "the groups fixture changed size");
        return out;
    }

    private static JsonNode eventChecksBody() throws IOException {
        for (JsonNode fixture : fixtures().path("responses")) {
            if ("event_checks".equals(fixture.path("name").asText())) {
                return fixture.path("body");
            }
        }
        throw new AssertionError("no fixture named event_checks");
    }

    private static Event read(String body) throws IOException {
        try (FakeApi api = FakeApi.json(200, body)) {
            return FingerlyClient.builder().secretKey(SECRET_KEY).allowInsecureLoopback(true)
                    .endpoint(api.url()).build().events().get(REQUEST_ID);
        }
    }

    /** The getter for a group's typed field, such as {@code getIosSimulator} for {@code ios_simulator}. */
    private static Method getterOf(String group) throws NoSuchMethodException {
        StringBuilder name = new StringBuilder("get");
        for (String part : group.split("_")) {
            name.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return Checks.class.getMethod(name.toString());
    }

    @Test
    void readsTheEventChecksFixture() throws IOException {
        JsonNode want = eventChecksBody();
        Event event = read(want.toString());

        Checks checks = event.getChecks().orElseThrow();
        assertEquals(want.path("checks").size(), checks.asMap().size());
        assertTrue(checks.getOther().isEmpty());

        Check vpn = checks.getVpn().orElseThrow();
        assertEquals(CheckResult.FOUND, vpn.getResult());
        assertEquals(Confidence.HIGH, vpn.getConfidence());
        assertNull(vpn.getReason());
        assertFalse(vpn.isPartial());

        Check tor = checks.getTor().orElseThrow();
        assertEquals(CheckResult.NOT_FOUND, tor.getResult());
        assertFalse(tor.isPartial());
        assertNull(tor.getConfidence());
        assertNull(tor.getReason());

        Check residential = checks.getResidentialProxy().orElseThrow();
        assertEquals(CheckResult.NOT_FOUND, residential.getResult());
        assertTrue(residential.isPartial());

        Check farm = checks.getDeviceFarm().orElseThrow();
        assertEquals(CheckResult.NOT_CHECKED, farm.getResult());
        assertEquals(CheckReason.NO_HISTORY, farm.getReason());
        assertNull(farm.getConfidence());
        assertEquals(CheckReason.NOT_IN_REPORT, checks.getBrowserTampering().orElseThrow().getReason());
        assertEquals(CheckReason.NOT_SUPPORTED, checks.getDeveloperTools().orElseThrow().getReason());
        assertEquals(CheckReason.LEARNING, checks.getHighActivity().orElseThrow().getReason());

        // A group that does not apply is absent, not a default check.
        assertFalse(checks.getRootedDevice().isPresent());
        assertFalse(checks.get(Signal.ROOTED_DEVICE).isPresent());
        assertSame(vpn, checks.get(Signal.VPN).orElseThrow());

        // Every fixture entry reads the same through the map.
        want.path("checks").fields().forEachRemaining(entry -> {
            Check got = checks.get(entry.getKey()).orElseThrow();
            JsonNode check = entry.getValue();
            assertEquals(check.path("result").asText(), got.getResult(), entry.getKey());
            assertEquals(check.path("reason").isTextual() ? check.path("reason").asText() : null,
                    got.getReason(), entry.getKey());
            assertEquals(check.path("confidence").isTextual()
                    ? check.path("confidence").asText() : null, got.getConfidence(), entry.getKey());
            assertEquals(check.path("partial").asBoolean(false), got.isPartial(), entry.getKey());
        });

        VisitorTimes visitor = event.getVisitor().orElseThrow();
        assertEquals(Instant.parse("2026-09-15T08:30:00.123Z"), visitor.getFirstSeenAt());
        assertEquals(Instant.parse(want.path("visitor").path("first_seen_at").asText()),
                visitor.getFirstSeenAt());
        assertEquals(Instant.parse(want.path("visitor").path("last_seen_at").asText()),
                visitor.getLastSeenAt().orElseThrow());

        Velocity velocity = event.getVelocity().orElseThrow();
        VelocityWindow events = velocity.getEvents().orElseThrow();
        assertEquals(1, events.getMinutes5());
        assertEquals(3, events.getHours1());
        assertEquals(12, events.getHours24());
        VelocityWindow ipEvents = velocity.getIpEvents().orElseThrow();
        assertEquals(2, ipEvents.getMinutes5());
        assertEquals(7, ipEvents.getHours1());
        assertEquals(40, ipEvents.getHours24());
        VelocityWindow networks = velocity.getDistinctNetworks().orElseThrow();
        assertEquals(1, networks.getMinutes5());
        assertEquals(2, networks.getHours1());
        assertEquals(3, networks.getHours24());
        VelocityWindow countries = velocity.getDistinctCountries().orElseThrow();
        assertEquals(1, countries.getMinutes5());
        assertEquals(1, countries.getHours1());
        assertEquals(2, countries.getHours24());

        List<EventTrigger> triggers = event.getTriggers();
        assertEquals(2, triggers.size());
        assertEquals(Signal.VPN_PUBLIC, triggers.get(0).getSignal());
        assertEquals(Signal.VPN, triggers.get(0).getGroup());
        assertEquals(20, triggers.get(0).getWeight());
        assertEquals(Confidence.HIGH, triggers.get(0).getConfidence());
        assertEquals(Signal.VPN_MOBILE, triggers.get(1).getSignal());
        assertEquals(Signal.VPN, triggers.get(1).getGroup());
        assertEquals(10, triggers.get(1).getWeight());
        assertEquals(Confidence.MEDIUM, triggers.get(1).getConfidence());
    }

    @Test
    void typedFieldsAreExactlyTheServerGroups() throws Exception {
        BeanDescription description = Json.MAPPER.getDeserializationConfig()
                .introspect(Json.MAPPER.constructType(Checks.class));
        List<String> keys = new ArrayList<>();
        for (BeanPropertyDefinition property : description.findProperties()) {
            if (property.getPrimaryType().getRawClass() == Check.class) {
                keys.add(property.getName());
            }
        }
        // Declared in the catalogue's order, so the lists match exactly.
        assertEquals(groups(), keys);
        for (String group : groups()) {
            assertEquals(Optional.class, getterOf(group).getReturnType(), group);
        }
    }

    @Test
    void everyGroupLandsInItsOwnField() throws Exception {
        // Each group's reason is its own name, so a key wired to the wrong
        // field shows up as a mismatch.
        ObjectNode checks = Json.MAPPER.createObjectNode();
        for (String group : groups()) {
            checks.putObject(group).put("result", CheckResult.NOT_CHECKED).put("reason", group);
        }
        Checks decoded = read(Fixtures.event("\"checks\":" + checks + ",")).getChecks().orElseThrow();

        assertEquals(groups(), new ArrayList<>(decoded.asMap().keySet()));
        assertTrue(decoded.getOther().isEmpty());
        for (String group : groups()) {
            Optional<?> typed = (Optional<?>) getterOf(group).invoke(decoded);
            assertEquals(group, ((Check) typed.orElseThrow()).getReason(), group);
            assertEquals(group, decoded.get(group).orElseThrow().getReason(), group);
        }
    }

    @Test
    void unknownGroupsAndReasonsSurvive() throws IOException {
        String extra = "\"checks\":{"
                + "\"vpn\":{\"result\":\"not_checked\",\"reason\":\"a_reason_from_the_future\"},"
                + "\"a_group_from_the_future\":{\"result\":\"found\",\"confidence\":\"high\"},"
                + "\"tor\":{\"result\":\"a_result_from_the_future\"}"
                + "},";
        Checks checks = read(Fixtures.event(extra)).getChecks().orElseThrow();

        assertEquals("a_reason_from_the_future", checks.getVpn().orElseThrow().getReason());
        assertEquals("a_result_from_the_future", checks.getTor().orElseThrow().getResult());
        Check future = checks.getOther().get("a_group_from_the_future");
        assertEquals(CheckResult.FOUND, future.getResult());
        assertEquals(Confidence.HIGH, future.getConfidence());
        assertSame(future, checks.get("a_group_from_the_future").orElseThrow());
        assertEquals(List.of(Signal.TOR, Signal.VPN, "a_group_from_the_future"),
                new ArrayList<>(checks.asMap().keySet()));
    }

    @Test
    void newFieldsAreOptional() throws IOException {
        Event event = read(Fixtures.event());

        assertFalse(event.getChecks().isPresent());
        assertFalse(event.getVisitor().isPresent());
        assertFalse(event.getVelocity().isPresent());
    }

    @Test
    void partialValuesReadAsAbsent() throws IOException {
        String extra = "\"checks\":{\"vpn\":{\"confidence\":\"high\"},\"tor\":null,"
                + "\"a_group_from_the_future\":{}},"
                + "\"visitor\":{\"last_seen_at\":\"2026-09-17T11:00:00.000Z\"},"
                + "\"velocity\":{\"events\":{\"minutes_5\":1,\"hours_1\":2,\"hours_24\":3}},";
        Event event = read(Fixtures.event(extra));

        // A check without a result is no check: never a present check with a null result.
        Checks checks = event.getChecks().orElseThrow();
        assertFalse(checks.getVpn().isPresent());
        assertFalse(checks.getTor().isPresent());
        assertTrue(checks.asMap().isEmpty());
        // Visitor times without the first sighting are not handed out.
        assertFalse(event.getVisitor().isPresent());
        assertTrue(event.getVelocity().orElseThrow().getEvents().isPresent());
        assertFalse(event.getVelocity().orElseThrow().getIpEvents().isPresent());
        assertFalse(event.getVelocity().orElseThrow().getDistinctNetworks().isPresent());
        assertFalse(event.getVelocity().orElseThrow().getDistinctCountries().isPresent());
    }

    @Test
    void velocityWithoutDistinctWindowsReadsThemAsAbsent() throws IOException {
        String window = "{\"minutes_5\":1,\"hours_1\":2,\"hours_24\":3}";
        Velocity velocity = read(Fixtures.event("\"velocity\":{\"events\":" + window
                + ",\"ip_events\":" + window + ",\"distinct_countries\":null},"))
                .getVelocity().orElseThrow();

        assertTrue(velocity.getEvents().isPresent());
        assertTrue(velocity.getIpEvents().isPresent());
        assertFalse(velocity.getDistinctNetworks().isPresent());
        assertFalse(velocity.getDistinctCountries().isPresent());
    }

    @Test
    void aNewVisitorHasNoLastSeen() throws IOException {
        Event event = read(Fixtures.event(
                "\"visitor\":{\"first_seen_at\":\"2026-09-17T12:00:00.000Z\"},"));

        VisitorTimes visitor = event.getVisitor().orElseThrow();
        assertEquals(Instant.parse("2026-09-17T12:00:00Z"), visitor.getFirstSeenAt());
        assertFalse(visitor.getLastSeenAt().isPresent());
    }

    @Test
    void listRowsCarryTheNewFields() throws IOException {
        String row = eventChecksBody().toString();
        try (FakeApi api = FakeApi.json(200, "{\"rows\":[" + row + "],\"page\":1,\"page_size\":10}")) {
            Event got = FingerlyClient.builder().secretKey(SECRET_KEY).allowInsecureLoopback(true)
                    .endpoint(api.url()).build().events().list().getRows().get(0);

            assertEquals(CheckResult.FOUND, got.getChecks().flatMap(Checks::getVpn)
                    .orElseThrow().getResult());
            assertTrue(got.getVisitor().isPresent());
            assertTrue(got.getVelocity().flatMap(Velocity::getIpEvents).isPresent());
            assertEquals(Signal.VPN, got.getTriggers().get(0).getGroup());
        }
    }
}
