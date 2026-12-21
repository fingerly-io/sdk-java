package io.fingerly.server;

import static io.fingerly.server.Fixtures.REQUEST_ID;
import static io.fingerly.server.Fixtures.SECRET_KEY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FingerlyClientTest {

    private static FingerlyClient client(FakeApi api) {
        return FingerlyClient.builder().secretKey(SECRET_KEY).allowInsecureLoopback(true).endpoint(api.url()).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "not-a-fingerly-key",
        "fly_pk_production_test",
        "fly_px_development_test",
        "fly_mk_test",
        "fly_sk_unknown_test",
        "fly_sk_production_",
        "fly_sk_production_test\n",
    })
    void rejectsUnsupportedKeys(String secretKey) {
        assertThrows(IllegalArgumentException.class, () -> FingerlyClient.builder()
                .secretKey(secretKey)
                .endpoint("https://custom.test")
                .build());
    }

    @Test
    void rejectsInvalidEndpoints() {
        for (String endpoint : new String[] {
            "file:///private", "https://user:pass@host", "https://host?key=value",
            "https://host#fragment", "not-a-url",
        }) {
            assertThrows(IllegalArgumentException.class,
                    () -> FingerlyClient.builder().secretKey(SECRET_KEY).endpoint(endpoint).build(),
                    endpoint);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "http://api.example.invalid",
        "http://192.0.2.10:8080",
        "http://127.0.0.2",
        "https://api.example.invalid/prefix",
        "https://api.example.invalid/a/../b",
        "https://api.example.invalid?",
        "https://api.example.invalid#",
        "https://api.example.invalid\n",
        "https://api.example.invalid ",
        "https://api.example.invalid\r\nx-injected: 1",
        "https://api.example.invalid:0",
    })
    void rejectsAnEndpointThatIsNotABareHttpsOrigin(String endpoint) {
        for (boolean loopbackFlag : new boolean[] {false, true}) {
            IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                    () -> FingerlyClient.builder().secretKey(SECRET_KEY)
                            .allowInsecureLoopback(loopbackFlag).endpoint(endpoint).build(),
                    endpoint);
            assertFalse(refused.getMessage().contains("example.invalid"), refused.getMessage());
            assertFalse(refused.getMessage().contains(SECRET_KEY), refused.getMessage());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://127.0.0.1:9", "http://localhost:9", "http://[::1]:9"})
    void acceptsAPlainHttpLoopbackEndpointOnlyWithTheDevelopmentFlag(String endpoint) {
        assertThrows(IllegalArgumentException.class,
                () -> FingerlyClient.builder().secretKey(SECRET_KEY).endpoint(endpoint).build());
        FingerlyClient.builder().secretKey(SECRET_KEY)
                .allowInsecureLoopback(true).endpoint(endpoint).build();
    }

    @Test
    void storesOnlyTheParsedPartsOfAnEndpoint() {
        assertTrue(FingerlyClient.builder().secretKey(SECRET_KEY)
                .endpoint("https://API.example.invalid:8443/").build().toString()
                .contains("baseUrl=https://api.example.invalid:8443/api/v1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1", "v0", "v1/../v2", "v2?key=value", "v2\n"})
    void rejectsInvalidApiVersions(String apiVersion) {
        assertThrows(IllegalArgumentException.class, () -> FingerlyClient.builder()
                .secretKey(SECRET_KEY)
                .apiVersion(apiVersion)
                .build());
    }

    @Test
    void rejectsInvalidTimeouts() {
        for (Duration timeout : new Duration[] {Duration.ZERO, Duration.ofSeconds(-1), null}) {
            assertThrows(IllegalArgumentException.class,
                    () -> FingerlyClient.builder().secretKey(SECRET_KEY).timeout(timeout).build());
        }
    }

    @Test
    void sendsTheKeyAndIdentifiesTheSdk() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event())) {
            client(api).events().get(REQUEST_ID);

            FakeApi.Recorded request = api.first();
            assertEquals(SECRET_KEY, request.header("X-Api-Key"));
            assertEquals("application/json", request.header("Accept"));
            assertTrue(request.header("User-Agent").startsWith("fingerly-java/"));
            assertEquals("/api/v1/events/" + REQUEST_ID, request.path);
        }
    }

    @Test
    void escapesTheRequestIdIntoOneSegment() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event())) {
            client(api).events().get("id/a");
            assertEquals("/api/v1/events/id%2Fa", api.first().path);
        }
    }

    @Test
    void appliesTheApiVersionToEveryRequest() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event())) {
            FingerlyClient fingerly = FingerlyClient.builder()
                    .secretKey(SECRET_KEY)
                    .allowInsecureLoopback(true).endpoint(api.url())
                    .apiVersion("v2")
                    .build();
            fingerly.events().get(REQUEST_ID);
            assertEquals("/api/v2/events/" + REQUEST_ID, api.first().path);
        }
    }

    @Test
    void neverFollowsRedirects() throws IOException {
        try (FakeApi elsewhere = FakeApi.json(200, Fixtures.event());
                FakeApi api = FakeApi.start(exchange -> {
                    exchange.getResponseHeaders().add("Location", elsewhere.url() + "/api/v1/events/x");
                    try {
                        exchange.sendResponseHeaders(302, -1);
                    } catch (IOException cause) {
                        throw new IllegalStateException(cause);
                    }
                })) {

            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get(REQUEST_ID));
            assertEquals(302, failure.getStatus());
            assertEquals(0, elsewhere.callCount(), "the secret key was replayed to another host");
        }
    }

    @Test
    void reportsStructuredErrorMetadata() throws IOException {
        try (FakeApi api = FakeApi.json(404, Fixtures.error("event_not_found", 404))) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get("missing"));

            assertEquals(404, failure.getStatus());
            assertEquals("event_not_found", failure.getCode());
            assertEquals("trace", failure.getRequestId());
            assertTrue(failure.isEventNotFound());
        }
    }

    @Test
    void eventNotFoundIsNarrow() throws IOException {
        try (FakeApi api = FakeApi.json(404, Fixtures.error("other", 404))) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get("missing"));
            assertFalse(failure.isEventNotFound());
        }
        try (FakeApi api = FakeApi.json(410, Fixtures.error("event_not_found", 410))) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get("missing"));
            assertFalse(failure.isEventNotFound());
        }
    }

    @Test
    void neverExposesTheBodyOrTheKey() throws IOException {
        try (FakeApi api = FakeApi.start(exchange -> FakeApi.respond(exchange, 502, SECRET_KEY))) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get("missing"));

            assertEquals("Fingerly API returned HTTP 502", failure.getMessage());
            assertFalse(failure.getMessage().contains(SECRET_KEY));
            assertNull(failure.getCode());
        }
    }

    @Test
    void redactsTheKeyFromErrorMetadata() throws IOException {
        String body = "{\"error\":{\"code\":\"unauthorized\",\"details\":{\"presented\":\""
                + SECRET_KEY + "\"}},\"request_id\":\"trace-" + SECRET_KEY + "\"}";
        try (FakeApi api = FakeApi.json(401, body)) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get("missing"));

            assertEquals("trace-[redacted]", failure.getRequestId());
            assertNotNull(failure.getDetails());
            assertEquals("[redacted]", failure.getDetails().path("presented").asText());
        }
    }

    @Test
    void timesOutWhileReceivingTheBody() throws IOException {
        try (FakeApi api = FakeApi.start(exchange -> {
            try {
                // Headers sent, body never finishes.
                exchange.sendResponseHeaders(200, 1024);
                exchange.getResponseBody().write('{');
                exchange.getResponseBody().flush();
                Thread.sleep(2000);
            } catch (IOException | InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        })) {
            FingerlyClient fingerly = FingerlyClient.builder()
                    .secretKey(SECRET_KEY)
                    .allowInsecureLoopback(true).endpoint(api.url())
                    .timeout(Duration.ofMillis(200))
                    .build();
            assertThrows(FingerlyTimeoutException.class, () -> fingerly.events().get(REQUEST_ID));
        }
    }

    /** The deadline must close the connection on every JDK, not only from 16. */
    @Test
    void closesTheConnectionWhenTheDeadlinePasses() throws Exception {
        java.util.concurrent.CountDownLatch closed = new java.util.concurrent.CountDownLatch(1);
        try (FakeApi api = FakeApi.start(exchange -> {
            try {
                exchange.sendResponseHeaders(200, 1 << 20);
                for (int i = 0; i < 100; i++) {
                    exchange.getResponseBody().write(' ');
                    exchange.getResponseBody().flush();
                    Thread.sleep(50);
                }
            } catch (IOException hungUp) {
                closed.countDown();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        })) {
            FingerlyClient fingerly = FingerlyClient.builder()
                    .secretKey(SECRET_KEY)
                    .allowInsecureLoopback(true).endpoint(api.url())
                    .timeout(Duration.ofMillis(300))
                    .build();
            assertThrows(FingerlyTimeoutException.class, () -> fingerly.events().get(REQUEST_ID));
            assertTrue(closed.await(2, java.util.concurrent.TimeUnit.SECONDS),
                    "the connection was left open after the deadline");
        }
    }

    @Test
    void refusesAnAnswerLargerThanFourMebibytes() throws IOException {
        byte[] big = new byte[BoundedBody.LIMIT + 1];
        java.util.Arrays.fill(big, (byte) ' ');
        try (FakeApi api = FakeApi.start(exchange -> {
            try {
                exchange.sendResponseHeaders(200, 0);
                exchange.getResponseBody().write(big);
            } catch (IOException hungUp) {
                // The client stops reading at the limit.
            }
        })) {
            FingerlyException failure = assertThrows(FingerlyException.class,
                    () -> client(api).events().get(REQUEST_ID));
            assertFalse(failure instanceof FingerlyConnectionException, failure.toString());
            assertTrue(failure.getMessage().contains("larger than"), failure.getMessage());
        }
    }

    @Test
    void decodesACompressedAnswer() throws IOException {
        try (FakeApi api = FakeApi.start(exchange -> {
            try {
                java.io.ByteArrayOutputStream packed = new java.io.ByteArrayOutputStream();
                try (java.util.zip.GZIPOutputStream gzip = new java.util.zip.GZIPOutputStream(packed)) {
                    gzip.write(Fixtures.event().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                exchange.getResponseHeaders().add("Content-Encoding", "gzip");
                exchange.sendResponseHeaders(200, packed.size());
                exchange.getResponseBody().write(packed.toByteArray());
            } catch (IOException cause) {
                throw new IllegalStateException(cause);
            }
        })) {
            assertEquals(REQUEST_ID, client(api).events().get(REQUEST_ID).getEvent().getRequestId());
        }
    }

    @Test
    void carriesRetryAfterAndTheRequestIdOnAnApiError() throws IOException {
        try (FakeApi api = FakeApi.start(exchange -> {
            exchange.getResponseHeaders().add("Retry-After", "7");
            exchange.getResponseHeaders().add("X-Request-Id", "from-header");
            FakeApi.respond(exchange, 429, "{\"error\":{\"code\":\"rate_limited\"}}");
        })) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get(REQUEST_ID));
            assertEquals(429, failure.getStatus());
            assertEquals("rate_limited", failure.getCode());
            assertEquals(7, failure.getRetryAfter());
            assertEquals("from-header", failure.getRequestId(), "header is the fallback");
            assertEquals(1, api.callCount(), "reads never retry, not even a 429");
        }
    }

    @Test
    void parsesRetryAfterInEitherForm() {
        assertEquals(120, FingerlyClient.retryAfter("120"));
        assertNull(FingerlyClient.retryAfter(null));
        assertNull(FingerlyClient.retryAfter("soon"));
        assertEquals(0, FingerlyClient.retryAfter("Wed, 21 Oct 2015 07:28:00 GMT"), "past dates wait 0");
        String later = java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME.format(
                java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC).plusSeconds(90));
        Integer seconds = FingerlyClient.retryAfter(later);
        assertTrue(seconds >= 85 && seconds <= 90, String.valueOf(seconds));
    }

    @Test
    void treatsARedirectAsAnApiErrorWithItsMetadata() throws IOException {
        try (FakeApi api = FakeApi.start(exchange -> {
            exchange.getResponseHeaders().add("Location", "https://elsewhere.test/");
            exchange.getResponseHeaders().add("X-Request-Id", "moved");
            try {
                exchange.sendResponseHeaders(301, -1);
            } catch (IOException cause) {
                throw new IllegalStateException(cause);
            }
        })) {
            FingerlyApiException failure = assertThrows(FingerlyApiException.class,
                    () -> client(api).events().get(REQUEST_ID));
            assertEquals(301, failure.getStatus());
            assertEquals("moved", failure.getRequestId());
            assertNull(failure.getRetryAfter());
        }
    }

    @Test
    void neverEchoesAnInvalidSuccessBody() throws IOException {
        String secretish = "PRIVATE-CONTENT-7f3a";
        try (FakeApi api = FakeApi.json(200, "{\"request_id\": " + secretish + "}")) {
            FingerlyException failure = assertThrows(FingerlyException.class,
                    () -> client(api).events().get(REQUEST_ID));
            java.io.StringWriter trace = new java.io.StringWriter();
            failure.printStackTrace(new java.io.PrintWriter(trace));
            assertFalse(trace.toString().contains(secretish), trace.toString());
        }
        try (FakeApi api = FakeApi.json(200, "{\"occurred_at\": \"" + secretish + "\"}")) {
            FingerlyException failure = assertThrows(FingerlyException.class,
                    () -> client(api).events().get(REQUEST_ID));
            java.io.StringWriter trace = new java.io.StringWriter();
            failure.printStackTrace(new java.io.PrintWriter(trace));
            assertFalse(trace.toString().contains(secretish), trace.toString());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", ".", ".."})
    void refusesARequestIdThatIsNotOne(String requestId) throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event())) {
            assertThrows(IllegalArgumentException.class, () -> client(api).events().get(requestId));
            assertThrows(IllegalArgumentException.class, () -> client(api).events().get(null));
            assertEquals(0, api.callCount());
        }
    }

    @Test
    void reportsAnUnreachableApi() {
        // Port 1 on loopback refuses immediately.
        FingerlyClient fingerly = FingerlyClient.builder()
                .secretKey(SECRET_KEY)
                .allowInsecureLoopback(true).endpoint("http://127.0.0.1:1")
                .build();
        assertThrows(FingerlyConnectionException.class, () -> fingerly.events().get(REQUEST_ID));
    }

    @Test
    void neverRetries() throws IOException {
        try (FakeApi api = FakeApi.json(404, Fixtures.error("event_not_found", 404))) {
            FingerlyClient fingerly = client(api);
            assertThrows(FingerlyApiException.class, () -> fingerly.events().get("id"));
            assertThrows(FingerlyApiException.class, () -> fingerly.events().list());
            assertEquals(2, api.callCount());
        }
    }

    @Test
    void reusesOneEventsService() throws IOException {
        try (FakeApi api = FakeApi.json(200, Fixtures.event())) {
            FingerlyClient fingerly = client(api);
            assertSame(fingerly.events(), fingerly.events());
        }
    }

    @Test
    void decodesOccurredAtAsAnInstant() throws IOException {
        String body = Fixtures.event(event -> event.put("occurred_at", "2026-09-17T14:00:00.250+02:00"));
        try (FakeApi api = FakeApi.json(200, body)) {
            EventObject event = client(api).events().get(REQUEST_ID).getEvent();
            assertEquals(Instant.parse("2026-09-17T12:00:00.250Z"), event.getOccurredAt());
        }
    }
}
