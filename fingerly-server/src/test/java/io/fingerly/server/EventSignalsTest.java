package io.fingerly.server;

import static io.fingerly.server.Fixtures.REQUEST_ID;
import static io.fingerly.server.Fixtures.SECRET_KEY;
import static io.fingerly.server.Fixtures.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** The 36 signal groups, the bucket for groups added later, and velocity. */
class EventSignalsTest {

    private static List<String> groups() {
        List<String> out = new ArrayList<>();
        Fixtures.contract().path("groups").forEach(group -> out.add(group.asText()));
        return out;
    }

    private static Method getterOf(String group) throws NoSuchMethodException {
        StringBuilder name = new StringBuilder("get");
        for (String part : group.split("_")) {
            name.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return EventSignals.class.getMethod(name.toString());
    }

    private static EventObject read(Consumer<ObjectNode> edit) throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event(edit))) {
            return FingerlyClient.builder().secretKey(SECRET_KEY).allowInsecureLoopback(true)
                    .endpoint(api.url()).build().events().get(REQUEST_ID).getEvent();
        }
    }

    @Test
    void typedFieldsAreExactlyTheServerGroups() throws Exception {
        BeanDescription description = Json.MAPPER.getDeserializationConfig()
                .introspect(Json.MAPPER.constructType(EventSignals.class));
        List<String> keys = new ArrayList<>();
        for (BeanPropertyDefinition property : description.findProperties()) {
            if (property.getPrimaryType().getRawClass() == EventSignalGroup.class) {
                keys.add(property.getName());
            }
        }
        // Declared in the catalogue's order, so the lists match exactly.
        assertEquals(groups(), keys);
        assertEquals(groups(), EventSignals.GROUPS);
        for (String group : groups()) {
            assertEquals(Optional.class, getterOf(group).getReturnType(), group);
        }
    }

    @Test
    void everyGroupLandsInItsOwnField() throws Exception {
        // Each group's reason is its own name, so a key wired to the wrong
        // field shows up as a mismatch.
        EventSignals decoded = read(event -> {
            ObjectNode signals = event.putObject("signals");
            for (String group : groups()) {
                signals.putObject(group).put("result", CheckResult.NOT_CHECKED).putNull("confidence")
                        .put("partial", false).put("reason", group).putArray("fired");
            }
        }).getSignals().orElseThrow();

        assertEquals(groups(), new ArrayList<>(decoded.asMap().keySet()));
        assertTrue(decoded.getOther().isEmpty());
        for (String group : groups()) {
            Optional<?> typed = (Optional<?>) getterOf(group).invoke(decoded);
            assertEquals(Optional.of(group), ((EventSignalGroup) typed.orElseThrow()).getReason(), group);
            assertEquals(Optional.of(group), decoded.get(group).orElseThrow().getReason(), group);
        }
    }

    @Test
    void aGroupTheEventDidNotRecordIsEmpty() throws IOException {
        EventSignals decoded = read(event -> at(event, "signals").putNull(Signal.VPN))
                .getSignals().orElseThrow();

        assertFalse(decoded.getVpn().isPresent());
        assertFalse(decoded.get(Signal.VPN).isPresent());
        assertFalse(decoded.asMap().containsKey(Signal.VPN));
        assertEquals(EventSignals.GROUPS.size() - 1, decoded.asMap().size());
    }

    @Test
    void groupsAddedLaterAndUnknownValuesSurvive() throws IOException {
        EventSignals decoded = read(event -> {
            ObjectNode signals = at(event, "signals");
            at(signals, Signal.VPN).put("result", CheckResult.NOT_CHECKED)
                    .put("reason", "a_reason_from_the_future");
            signals.putObject("a_group_from_the_future").put("result", CheckResult.FOUND)
                    .put("confidence", "certain").put("partial", false).putNull("reason")
                    .putArray("fired").addObject().put("signal", "a_signal_from_the_future")
                    .put("weight", 3).put("confidence", "certain");
            signals.putNull("a_group_not_recorded");
        }).getSignals().orElseThrow();

        assertEquals(Optional.of("a_reason_from_the_future"), decoded.getVpn().orElseThrow().getReason());
        EventSignalGroup future = decoded.getOther().get("a_group_from_the_future");
        assertEquals(Optional.of("certain"), future.getConfidence());
        assertEquals("a_signal_from_the_future", future.getFired().get(0).getSignal());
        assertEquals(3, future.getFired().get(0).getWeight());
        assertFalse(decoded.getOther().containsKey("a_group_not_recorded"));
        assertFalse(decoded.get("a_group_not_recorded").isPresent());
    }

    @Test
    void aGroupAddedLaterMustStillBeAGroup() {
        FingerlyException failure = assertThrows(FingerlyException.class, () -> read(event ->
                at(event, "signals").putObject("a_group_from_the_future").put("result", "found")));
        assertTrue(failure.getMessage().endsWith("signals.a_group_from_the_future.confidence is missing"),
                failure.getMessage());
    }

    @Test
    void firedListsAreNeverNull() throws IOException {
        EventSignalGroup tor = read(event -> { }).getSignals().orElseThrow().getTor().orElseThrow();
        assertTrue(tor.getFired().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> tor.getFired().clear());
    }

    @Test
    void velocityReadsWindowFirst() throws IOException {
        JsonNode want = Fixtures.body("event_web").path("velocity");
        EventVelocity velocity = read(event -> { }).getVelocity().orElseThrow();

        assertEquals(Optional.of(want.path("minutes_5").path("events").asInt()),
                velocity.getMinutes5().getEvents());
        assertEquals(Optional.of(want.path("hours_1").path("ip_events").asInt()),
                velocity.getHours1().getIpEvents());
        assertEquals(Optional.of(want.path("hours_24").path("distinct_countries").asInt()),
                velocity.getHours24().getDistinctCountries());
    }

    @Test
    void aCountThatWasNotCountedIsEmptyNotZero() throws IOException {
        EventVelocity velocity = read(event -> at(at(event, "velocity"), "hours_1")
                .putNull("distinct_networks")).getVelocity().orElseThrow();

        assertFalse(velocity.getHours1().getDistinctNetworks().isPresent());
        assertTrue(velocity.getHours1().getEvents().isPresent());
    }

    @Test
    void nullVelocityIsEmpty() throws IOException {
        assertFalse(read(event -> event.putNull("velocity")).getVelocity().isPresent());
    }

    @Test
    void aNewVisitorHasNoLastSeen() throws IOException {
        EventVisitor visitor = read(event -> at(event, "visitor").put("is_new", true)
                .putNull("last_seen_at")).getVisitor();

        assertTrue(visitor.isNew());
        assertFalse(visitor.getLastSeenAt().isPresent());
        assertTrue(visitor.getFirstSeenAt().isPresent());
    }
}
