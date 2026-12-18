package io.fingerly.server;

import static io.fingerly.server.Fixtures.REQUEST_ID;
import static io.fingerly.server.Fixtures.SECRET_KEY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void decodesAnEventAndKeepsTheRawBody() throws IOException {
        String extra = "\"tag\":\"checkout:8412\","
                + "\"suspect_score\":37,"
                + "\"suspect_level\":\"high\","
                + "\"future_field\":\"kept\",";
        try (FakeApi api = FakeApi.json(200, Fixtures.event(extra))) {
            Event event = client(api).events().get(REQUEST_ID);

            assertEquals("checkout:8412", event.getTag());
            assertEquals("high", event.getSuspectLevel());
            assertEquals(Optional.of(37), event.getSuspectScore());
            assertTrue(event.isScored());
            // A field added after this SDK shipped is still reachable.
            assertEquals("kept", event.getRaw().path("future_field").asText());
        }
    }

    @Test
    void decodesTheProjectId() throws IOException {
        String extra = "\"project_id\":\"0199a963-e400-7000-8000-0000000000a1\",";
        try (FakeApi api = FakeApi.json(200, Fixtures.event(extra))) {
            Event event = client(api).events().get(REQUEST_ID);

            assertEquals("0199a963-e400-7000-8000-0000000000a1", event.getProjectId());
        }
    }

    @Test
    void decodesAnEventWithoutAProjectId() throws IOException {
        // Servers older than projects do not send the field.
        try (FakeApi api = FakeApi.json(200, Fixtures.event())) {
            Event event = client(api).events().get(REQUEST_ID);

            assertEquals(REQUEST_ID, event.getRequestId());
            assertNull(event.getProjectId());
        }
    }

    @Test
    void decodesTriggers() throws IOException {
        String extra = "\"triggers\":[{\"signal\":\"tor\",\"weight\":14,\"confidence\":\"high\"}],";
        // The fixture's own empty triggers come after, so this one wins.
        String body = Fixtures.event(extra).replace("\"triggers\":[],", "");
        try (FakeApi api = FakeApi.json(200, body)) {
            Event event = client(api).events().get(REQUEST_ID);

            assertEquals(1, event.getTriggers().size());
            assertEquals("tor", event.getTriggers().get(0).getSignal());
            assertEquals(14, event.getTriggers().get(0).getWeight());
            assertEquals("high", event.getTriggers().get(0).getConfidence());
        }
    }

    @Test
    void unscoredIsNotZero() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event("\"suspect_score\":null,"))) {
            Event event = client(api).events().get(REQUEST_ID);
            assertFalse(event.isScored());
            assertEquals(Optional.empty(), event.getSuspectScore());
        }
        try (FakeApi api = FakeApi.json(200, Fixtures.event("\"suspect_score\":0,"))) {
            Event event = client(api).events().get(REQUEST_ID);
            assertTrue(event.isScored(), "a zero score is still a score");
            assertEquals(Optional.of(0), event.getSuspectScore());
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
    void anAiAgentMissingAFieldIsAbsent() throws IOException {
        String broken = "\"visitor_kind\":\"ai_bot\",\"ai\":{\"id\":\"gptbot\",\"name\":\"GPTBot\","
                + "\"provider\":\"openai\",\"provider_name\":\"OpenAI\",\"purpose\":\"training\",\"runtime\":\"provider_cloud\",\"declared\":true,"
                + "\"verification\":null},";
        try (FakeApi api = FakeApi.json(200, Fixtures.event(broken))) {
            Event event = client(api).events().get(REQUEST_ID);
            assertEquals(VisitorKind.AI_BOT, event.getVisitorKind());
            assertFalse(event.getAi().isPresent(), "a present agent never returns null from a getter");
        }
    }

    @Test
    void triggersAreNeverNull() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event().replace(",\"triggers\":[]", ""))) {
            Event event = client(api).events().get(REQUEST_ID);
            assertTrue(event.getTriggers().isEmpty());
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
        String body = "{\"rows\":[" + Fixtures.event() + "],\"page\":2,\"page_size\":20}";
        try (FakeApi api = FakeApi.json(200, body)) {
            EventPage page = client(api).events().list();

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
            java.util.concurrent.CompletableFuture<Event> pending =
                    client(api).events().getAsync(REQUEST_ID);
            assertTrue((System.nanoTime() - started) / 1_000_000 < 200, "getAsync blocked");
            assertEquals(REQUEST_ID,
                    pending.get(5, java.util.concurrent.TimeUnit.SECONDS).getRequestId());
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
        String body = Fixtures.event("\"future_field\":{\"nested\":[1,2]},");
        try (FakeApi api = FakeApi.json(200, body)) {
            Event event = client(api).events().get(REQUEST_ID);
            assertEquals(body, event.getRawJson());
            assertEquals(event.getRaw(), Json.MAPPER.readTree(event.getRawJson()));
        }
        try (FakeApi api = FakeApi.json(200, "{\"rows\":[],\"page\":1,\"page_size\":50}")) {
            assertEquals("{\"rows\":[],\"page\":1,\"page_size\":50}",
                    client(api).events().list().getRawJson());
        }
    }
}
