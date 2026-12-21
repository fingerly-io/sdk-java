package io.fingerly.server;

import static io.fingerly.server.Fixtures.REQUEST_ID;
import static io.fingerly.server.Fixtures.SECRET_KEY;
import static io.fingerly.server.Fixtures.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EventsServiceTest {

    private static FingerlyClient client(FakeApi api) {
        return FingerlyClient.builder().secretKey(SECRET_KEY).allowInsecureLoopback(true).endpoint(api.url()).build();
    }

    @Test
    void decodesAnEventReadAndKeepsTheRawBody() throws IOException {
        String body = Fixtures.event(event -> {
            event.put("tag", "checkout:8412");
            at(event, "risk").put("score", 37).put("level", SuspectLevel.HIGH);
            event.put("future_field", "kept");
        });
        try (FakeApi api = FakeApi.json(200, body)) {
            EventRead read = client(api).events().get(REQUEST_ID);
            EventObject event = read.getEvent();

            assertEquals(REQUEST_ID, event.getRequestId());
            assertEquals(Optional.of("checkout:8412"), event.getTag());
            assertEquals(SuspectLevel.HIGH, event.getRisk().orElseThrow().getLevel());
            assertEquals(37, event.getRisk().orElseThrow().getScore());
            assertFalse(read.hasDocument());
            assertFalse(read.getConsumedAt().isPresent());
            assertNull(read.getDocument());
            // A key added after this SDK shipped is still reachable.
            assertEquals("kept", event.getRaw().path("future_field").asText());
            assertEquals("kept", read.getRaw().path("event").path("future_field").asText());
        }
    }

    @Test
    void decodesTheConsumedTimeAndTheDocument() throws IOException {
        JsonNode archived = Fixtures.body("event_read_archived");
        try (FakeApi api = FakeApi.json(200, archived.toString())) {
            EventRead read = client(api).events().get(REQUEST_ID);

            assertTrue(read.hasDocument());
            assertEquals(Instant.parse(archived.path("consumed_at").asText()),
                    read.getConsumedAt().orElseThrow());
            assertEquals(archived.path("document"), read.getDocument());
        }
    }

    @Test
    void unscoredIsNotZero() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event(event -> {
            event.putNull("risk");
            event.putNull("signals");
        }))) {
            EventObject event = client(api).events().get(REQUEST_ID).getEvent();
            assertEquals(Optional.empty(), event.getRisk());
            assertEquals(Optional.empty(), event.getSignals());
        }
        try (FakeApi api = FakeApi.json(200, Fixtures.event(event -> at(event, "risk").put("score", 0)))) {
            EventObject event = client(api).events().get(REQUEST_ID).getEvent();
            assertEquals(0, event.getRisk().orElseThrow().getScore(), "a zero score is still a score");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "[]", "42"})
    void anEmptyOrNonObjectBodyIsAFingerlyException(String body) throws IOException {
        // Never a NullPointerException: Jackson reads an empty body or a JSON
        // null as a null event.
        try (FakeApi api = FakeApi.json(200, body)) {
            FingerlyClient fingerly = client(api);
            assertThrows(FingerlyException.class, () -> fingerly.events().get(REQUEST_ID));
            assertThrows(FingerlyException.class, () -> fingerly.events().list());
            assertThrows(FingerlyException.class, () -> fingerly.events().verify(REQUEST_ID));
        }
    }

    @Test
    void aFlatEventIsRefusedRatherThanReadAsNulls() throws IOException {
        String flat = "{\"request_id\":\"" + REQUEST_ID + "\",\"visitor_id\":\"v1\","
                + "\"occurred_at\":\"2026-09-17T12:00:00Z\",\"suspect_score\":12}";
        try (FakeApi api = FakeApi.json(200, flat)) {
            FingerlyException failure = assertThrows(FingerlyException.class,
                    () -> client(api).events().get(REQUEST_ID));
            assertEquals("Fingerly API returned an unexpected EventRead: event is missing",
                    failure.getMessage());
        }
    }

    @Test
    void anAiAgentMissingAFieldIsRefused() throws IOException {
        String body = Fixtures.event(event -> {
            ObjectNode visitor = at(event, "visitor");
            visitor.put("kind", VisitorKind.AI_BOT);
            visitor.putObject("ai").put("id", AiAgentId.GPTBOT).put("name", "GPTBot")
                    .put("provider", AiProvider.OPENAI).put("provider_name", "OpenAI")
                    .put("purpose", AiPurpose.TRAINING).put("runtime", AiRuntime.PROVIDER_CLOUD)
                    .put("declared", true).putNull("verification");
        });
        try (FakeApi api = FakeApi.json(200, body)) {
            FingerlyException failure = assertThrows(FingerlyException.class,
                    () -> client(api).events().get(REQUEST_ID));
            assertTrue(failure.getMessage().endsWith("event.visitor.ai.verification is null"),
                    failure.getMessage());
        }
    }

    @Test
    void encodesEveryFilter() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.page())) {
            Instant from = Instant.parse("2026-09-01T08:30:00Z");
            client(api).events().list(EventListParams.builder()
                    .from(from)
                    .to(from.plus(Duration.ofDays(1)))
                    .page(2)
                    .limit(20)
                    .visitor("visitor-test")
                    .level("high")
                    .kind(VisitorKind.AI_BOT)
                    .aiAgent(AiAgentId.CHATGPT_AGENT)
                    .aiProvider(AiProvider.OPENAI)
                    .aiPurpose(AiPurpose.USER_FETCH)
                    .build());

            String query = api.first().query;
            assertTrue(query.contains("kind=ai_bot"), query);
            assertTrue(query.contains("ai_agent=chatgpt-agent"), query);
            assertTrue(query.contains("ai_provider=openai"), query);
            assertTrue(query.contains("ai_purpose=user_fetch"), query);
            assertTrue(query.contains("from=2026-09-01T08%3A30%3A00Z"), query);
            assertTrue(query.contains("to=2026-09-02T08%3A30%3A00Z"), query);
            assertTrue(query.contains("page=2"), query);
            assertTrue(query.contains("limit=20"), query);
            assertTrue(query.contains("visitor=visitor-test"), query);
            assertTrue(query.contains("level=high"), query);
        }
    }

    @Test
    void omitsUnsetFilters() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.page())) {
            FingerlyClient fingerly = client(api);
            fingerly.events().list();
            fingerly.events().list(EventListParams.builder().build());

            for (FakeApi.Recorded request : api.requests) {
                assertEquals("/api/v1/events", request.path);
                assertEquals(null, request.query);
            }
        }
    }

    @Test
    void sendsWindowBoundsAsRfc3339InUtc() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.page())) {
            // An instant carries no zone, so the rendering must still be UTC.
            client(api).events().list(EventListParams.builder()
                    .from(Instant.parse("2026-09-01T08:30:00Z"))
                    .build());
            assertTrue(api.first().query.contains("2026-09-01T08%3A30%3A00Z"));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsUnusablePaging(int value) {
        assertThrows(IllegalArgumentException.class,
                () -> EventListParams.builder().page(value).build());
        assertThrows(IllegalArgumentException.class,
                () -> EventListParams.builder().limit(value).build());
    }

    /**
     * A missing event (never issued, or past retention) is reported at once,
     * in one request, rather than waited through.
     */
    @Test
    void reportsAMissingEventWithoutRetrying() throws IOException {
        try (FakeApi api = FakeApi.json(404, Fixtures.error("event_not_found", 404))) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get(REQUEST_ID));

            assertEquals(404, failure.getStatus());
            assertTrue(failure.isEventNotFound());
            assertFalse(failure.isPending());
            assertEquals(1, api.callCount());
        }
    }

    /**
     * An accepted request id whose event is still being recorded is a 404
     * of its own: an API error carrying Retry-After, distinct from a missing
     * event, and never retried by the SDK.
     */
    @Test
    void reportsAPendingEventWithRetryAfterWithoutRetrying() throws IOException {
        try (FakeApi api = FakeApi.start(exchange -> {
            exchange.getResponseHeaders().add("Retry-After", "2");
            FakeApi.respond(exchange, 404, Fixtures.error("event_pending", 404));
        })) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get(REQUEST_ID));

            assertEquals(404, failure.getStatus());
            assertEquals("event_pending", failure.getCode());
            assertTrue(failure.isPending());
            assertFalse(failure.isEventNotFound());
            assertEquals(2, failure.getRetryAfter());
            assertEquals(1, api.callCount());
        }
    }

    @Test
    void pendingIsNarrow() throws IOException {
        try (FakeApi api = FakeApi.json(429, Fixtures.error("event_pending", 429))) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get(REQUEST_ID));
            assertFalse(failure.isPending());
        }
        try (FakeApi api = FakeApi.json(404, Fixtures.error("other", 404))) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get(REQUEST_ID));
            assertFalse(failure.isPending());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 429, 500})
    void propagatesEveryOtherFailure(int status) throws IOException {
        try (FakeApi api = FakeApi.json(status, Fixtures.error("other", status))) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get(REQUEST_ID));

            assertEquals(status, failure.getStatus());
            assertEquals(1, api.callCount());
        }
    }

    @Test
    void pageExposesItsShape() throws IOException {
        String body = "{\"rows\":[" + Fixtures.eventObject() + "],\"page\":2,\"page_size\":20}";
        try (FakeApi api = FakeApi.json(200, body)) {
            EventList page = client(api).events().list();

            assertEquals(2, page.getPage());
            assertEquals(20, page.getPageSize());
            assertEquals(1, page.getRows().size());
            assertEquals(REQUEST_ID, page.getRows().get(0).getRequestId());
            assertSame(page.getRaw(), page.getRaw());
        }
    }

    @Test
    void readsAnEventWithoutHoldingTheCaller() throws Exception {
        try (FakeApi api = FakeApi.start(exchange -> {
            try {
                Thread.sleep(300);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            FakeApi.respond(exchange, 200, Fixtures.event());
        })) {
            long started = System.nanoTime();
            java.util.concurrent.CompletableFuture<EventRead> pending =
                    client(api).events().getAsync(REQUEST_ID);
            assertTrue((System.nanoTime() - started) / 1_000_000 < 200, "getAsync blocked");
            assertEquals(REQUEST_ID,
                    pending.get(5, java.util.concurrent.TimeUnit.SECONDS).getEvent().getRequestId());
        }
    }

    @Test
    void completesAsyncReadsWithTheSdkErrors() throws Exception {
        try (FakeApi api = FakeApi.json(404, Fixtures.error("event_not_found", 404))) {
            java.util.concurrent.ExecutionException failure = assertThrows(
                    java.util.concurrent.ExecutionException.class,
                    () -> client(api).events().getAsync(REQUEST_ID).get());
            assertTrue(failure.getCause() instanceof FingerlyApiException, failure.toString());
            assertTrue(((FingerlyApiException) failure.getCause()).isEventNotFound());
        }
        try (FakeApi api = FakeApi.start(exchange -> {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        })) {
            FingerlyClient slow = FingerlyClient.builder().secretKey(SECRET_KEY)
                    .allowInsecureLoopback(true).endpoint(api.url()).timeout(Duration.ofMillis(200)).build();
            java.util.concurrent.ExecutionException failure = assertThrows(
                    java.util.concurrent.ExecutionException.class,
                    () -> slow.events().getAsync(REQUEST_ID).get(3, java.util.concurrent.TimeUnit.SECONDS));
            assertTrue(failure.getCause() instanceof FingerlyTimeoutException, failure.toString());
        }
    }

    @Test
    void keepsTheBodyAsTheJsonTextItArrivedAs() throws IOException {
        String body = Fixtures.event(event -> event.putObject("future_field").putArray("nested").add(1).add(2));
        try (FakeApi api = FakeApi.json(200, body)) {
            EventRead read = client(api).events().get(REQUEST_ID);
            assertEquals(body, read.getRawJson());
            assertEquals(read.getRaw(), Json.MAPPER.readTree(read.getRawJson()));
            assertEquals(read.getEvent().getRaw(), Json.MAPPER.readTree(read.getEvent().getRawJson()));
        }
        try (FakeApi api = FakeApi.json(200, "{\"rows\":[],\"page\":1,\"page_size\":50}")) {
            assertEquals("{\"rows\":[],\"page\":1,\"page_size\":50}",
                    client(api).events().list().getRawJson());
        }
    }
}
