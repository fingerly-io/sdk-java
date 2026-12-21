<p align="center">
  <a href="https://fingerly.io">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fingerly-io/.github/main/assets/logo-dark.svg">
      <img src="https://raw.githubusercontent.com/fingerly-io/.github/main/assets/logo-light.svg" alt="Fingerly" height="44">
    </picture>
  </a>
</p>

<p align="center"><b>Fingerly for Java</b><br>Read events, verify webhooks and serve a first-party proxy from your JVM backend, with Spring Boot and WebFlux adapters.</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.fingerly/fingerly-server"><img src="https://img.shields.io/maven-central/v/io.fingerly/fingerly-server?style=flat-square" alt="Maven Central version"></a>
  <a href="https://github.com/fingerly-io/sdk-java/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/fingerly-io/sdk-java/ci.yml?branch=main&style=flat-square&label=CI" alt="CI status"></a>
  <img src="https://img.shields.io/badge/java-11%2B-blue?style=flat-square" alt="Java 11 or newer">
  <a href="https://github.com/fingerly-io/sdk-java/blob/main/LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-blue?style=flat-square" alt="Apache-2.0 licence"></a>
  <a href="https://docs.fingerly.io/docs/sdks/java"><img src="https://img.shields.io/badge/docs-docs.fingerly.io-blue?style=flat-square" alt="Documentation"></a>
</p>

<p align="center"><img src="https://raw.githubusercontent.com/fingerly-io/.github/main/assets/banner.webp" alt="Fingerly" width="100%"></p>

## What is this

`fingerly-java` is the server-side package for the JVM for [Fingerly](https://fingerly.io), which identifies the device behind every web and app session and scores how suspicious it is. Use it to protect signups, logins and payments: read the event the browser SDK produced with a server-only secret key, verify webhook signatures, and relay the browser SDK's traffic through your own domain.

Java 11 or newer, and Kotlin and Scala through the same artifacts. Releases are published to Maven Central from [github.com/fingerly-io/sdk-java](https://github.com/fingerly-io/sdk-java).

## Getting started

**1. Prerequisites.** A Fingerly account and a secret key (see [API keys and environments](https://docs.fingerly.io/docs/api-keys)). A webhook signing secret to verify webhooks, and a proxy key (see [Proxy integrations](https://docs.fingerly.io/docs/proxy-integrations)) for the proxy.

**2. Install.**

```xml
<dependency>
  <groupId>io.fingerly</groupId>
  <artifactId>fingerly-server</artifactId>
  <version>1.0.0</version>
</dependency>
```

```kotlin
implementation("io.fingerly:fingerly-server:1.0.0")
```

For the proxy, add the adapter for your stack as well (see [Artifacts](#artifacts)).

**3. Read an event.**

```java
import io.fingerly.server.EventList;
import io.fingerly.server.EventListParams;
import io.fingerly.server.EventObject;
import io.fingerly.server.FingerlyClient;
import io.fingerly.server.SuspectLevel;

FingerlyClient fingerly = FingerlyClient.builder()
    .secretKey(System.getenv("FINGERLY_SECRET_KEY"))
    .build();

EventObject event = fingerly.events().get(requestId).getEvent();
EventList page = fingerly.events().list(
    EventListParams.builder().level(SuspectLevel.HIGH).limit(50).build());
```

**4. Verify a webhook.**

```java
if (!Webhooks.verify(webhookSecret, body, timestamp, signature)) {
    return ResponseEntity.badRequest().build();
}

WebhookEvent delivery = Webhooks.parse(body);
deliveries.enqueue(delivery.getId(), body);   // deduplicate on the delivery ID
```

Full documentation: [docs.fingerly.io/docs/sdks/java](https://docs.fingerly.io/docs/sdks/java).

## Choose what you need

| I want to | Go to |
| --- | --- |
| Read an event, or verify a backend action | [Read events](#read-events), [Verify a backend action](#verify-a-backend-action) |
| Read without blocking a thread | [Blocking and non-blocking reads](#blocking-and-non-blocking-reads) |
| Handle errors and unscored events | [Errors](#errors), [Unscored events](#unscored-events) |
| Allow one free trial per iOS device | [DeviceCheck bits on iOS](#devicecheck-bits-on-ios) |
| Check a webhook signature | [Verify webhooks](#verify-webhooks) |
| Keep identification working behind content blockers | [First-party proxy](#first-party-proxy) |
| Pick the adapter for Spring Boot, Tomcat, Jetty or WebFlux | [Artifacts](#artifacts), [Adapters](#adapters) |
| See AI crawlers that never run JavaScript | [AI crawlers on your server](#ai-crawlers-on-your-server) |

## Contents

- [Artifacts](#artifacts)
- [Read events](#read-events)
- [The event object](#the-event-object)
- [Signals and velocity](#signals-and-velocity)
- [Blocking and non-blocking reads](#blocking-and-non-blocking-reads)
- [Deadlines, limits and connections](#deadlines-limits-and-connections)
- [Errors](#errors)
- [Unscored events](#unscored-events)
- [Read an event you just identified](#read-an-event-you-just-identified)
- [Named values](#named-values)
- [Verify a backend action](#verify-a-backend-action)
- [DeviceCheck bits on iOS](#devicecheck-bits-on-ios)
- [Verify webhooks](#verify-webhooks)
- [First-party proxy](#first-party-proxy)
- [AI crawlers on your server](#ai-crawlers-on-your-server)
- [Development and release preparation](#development-and-release-preparation)
- [Requirements](#requirements)
- [Documentation](#documentation)
- [Help](#help)
- [Licence](#licence)

## Artifacts

Java has no single HTTP server standard, so the proxy ships an adapter per standard. Take the core plus whichever one matches your stack.

| Artifact | Contains | For |
| --- | --- | --- |
| `io.fingerly:fingerly-server` | client, webhooks, proxy core, agent sightings | everything |
| `io.fingerly:fingerly-server-jakarta` | `FingerlyProxyFilter`, `FingerlyAgentSightingsFilter` | Spring Boot 3 and 4, Tomcat 10+, Jetty 11+ |
| `io.fingerly:fingerly-server-javax` | `FingerlyProxyFilter`, `FingerlyAgentSightingsFilter` | Spring Boot 2, Tomcat 9 and older |
| `io.fingerly:fingerly-server-webflux` | `FingerlyProxyWebFilter`, `FingerlyAgentSightingsWebFilter` | reactive Spring 5.3 to 7 (Spring Boot 2 to 4) |

The servlet APIs and Spring are `provided`: the container supplies them, so nothing here collides with what your application already has. The only runtime dependency is `jackson-databind`. Each jar carries its licence and an `Automatic-Module-Name` matching its package, such as `io.fingerly.server`.

## Read events

Event reads require `fly_sk_{production|staging|development}_…` keys. Requests go to `https://api.fingerly.io`; `endpoint()` overrides that. It takes `https://host` with an optional port and nothing else: a path, query, fragment, credentials, whitespace or control byte is refused by `build()`. A plain `http` endpoint is refused too, except for a local API with `allowInsecureLoopback(true)` and a host of `127.0.0.1`, `localhost` or `[::1]`. Public, proxy, management, malformed and unsupported keys are rejected before network access, by `build()` rather than by the first call. Requests do not follow redirects. `get` and `list` each perform one request and never retry. A null, empty, `.` or `..` request id is an `IllegalArgumentException`.

`get` returns an `EventRead`: `getEvent()`, the event object, and beside it `hasDocument()`, `getConsumedAt()` and `getDocument()`. `list` returns an `EventList` whose `getRows()` are event objects, with `getPage()` and `getPageSize()`. The `identification.completed` and `visitor.suspect` webhooks carry the same event object.

## The event object

An `EventObject` is one identification. Every key is always sent, with `null` where it has no value; a getter for such a key returns an empty `Optional`, and a getter that returns a plain value never returns null. An answer missing a key, or with a key of the wrong type, is a `FingerlyException` that names the key and never quotes its value. A key the API adds later is ignored by the types and kept in `getRaw()`.

| Getter | What it is |
| --- | --- |
| `getRequestId()`, `getProjectId()` | The identification and the project of the key that sent it |
| `getOccurredAt()` | When it happened, an `Instant` |
| `getEnvironment()` | `Environment.PRODUCTION`, `STAGING` or `DEVELOPMENT` |
| `getOrigin()`, `getTag()` | The page origin a browser sent, and your tag; empty when not sent |
| `getState()`, `getStateReason()` | `EventState.ENRICHED`, or `EventState.UNAVAILABLE` with a `StateReason` when the address could not be looked up |
| `getPage()` | `getHost()` and `getPath()` of the page the report came from; empty when it named none |
| `getVisitor()` | `getId()`, `getKind()`, `isIdentifiable()`, `isNew()`, `getConfidence()` (0 to 100), `getFirstSeenAt()`, `getLastSeenAt()` and `getAi()` |
| `getRisk()` | `getScore()`, `getLevel()` and `getThreshold()`; empty when the event was not scored |
| `getSignals()` | One `EventSignalGroup` per signal group; empty when the event was not scored |
| `getDevice()` | `getPlatform()`, `getKind()`, `getOs()` and `getAgent()` (`getName()`, `getVersion()`) |
| `getSdk()` | `getPlatform()`, `getVersion()` and `getKeyId()` of the SDK that sent the report |
| `getNetwork()` | `getIpNetwork()` (an IPv4 /24 or an IPv6 /40, never the address), `getAsn()`, `getLocation()` and `getAnonymity()`; empty when the address was unusable |
| `getVelocity()` | Counts over three windows; empty when nothing was counted |

`getVisitor().getId()` is empty exactly when `isIdentifiable()` is false: the report carried too little to identify anyone, such as a genuine embedded WebView. `getLastSeenAt()` is the last time the visitor was identified before this event, empty for a new visitor; it is exact within the last 25 hours, otherwise to within a day. Visitors are per project, so a visit in another environment counts.

`getNetwork().getAnonymity()` is what the address is: `Anonymity.TOR`, `RELAY`, `VPN`, `PROXY`, `HOSTING`, or `Anonymity.NONE` for an ordinary address. `getSignals()` is the scored evidence, what counted for your project, so the two can differ: an address can be `Anonymity.VPN` while the `vpn` group is `CheckResult.NOT_FOUND`, because your weighting does not use the signal that fired.

`getVisitor().getAi()` is present only when `getKind()` is `VisitorKind.AI_BOT`: an `AiAgent` with `getId()`, `getName()`, `getProvider()`, `getProviderName()`, `getPurpose()`, `getRuntime()`, `isDeclared()` and `getVerification()`, none of which is ever null. Code compares `getId()` with `AiAgentId` (such as `AiAgentId.CHATGPT_AGENT`) and `getProvider()` with `AiProvider` (such as `AiProvider.OPENAI`); `getName()` and `getProviderName()` are display text for people, such as `ChatGPT agent` and `OpenAI`. `getId()` and `getProvider()` are `Optional`, present exactly when `isDeclared()` is true. `getVerification().getResult()` is `AiVerificationResult.PASS` (confirmed to come from the operator it names), `AiVerificationResult.FAIL` (the name is borrowed: the request did not come from that operator) or `AiVerificationResult.NOT_ATTEMPTED` with method `AiVerificationMethod.NONE` (it could not be confirmed; the name is only the client's claim). `getVerification().getMethod()` names which check confirmed it, such as `AiVerificationMethod.SIGNATURE` or `AiVerificationMethod.IP_LIST`. Only clients that run the Fingerly SDK produce events, so crawlers that do not run JavaScript never appear; [AI crawlers on your server](#ai-crawlers-on-your-server) covers those. `EventListParams.Builder` filters on `kind()`, `aiAgent()` (an agent identifier, such as `AiAgentId.CHATGPT_AGENT`), `aiProvider()` (a provider identifier, such as `AiProvider.OPENAI`, not its display name) and `aiPurpose()`; the server rejects an identifier it does not know.

```java
EventList fetches = fingerly.events().list(EventListParams.builder()
    .kind(VisitorKind.AI_BOT)
    .aiPurpose(AiPurpose.USER_FETCH)
    .build());
```

An identifier is the agent's claim, so a decision about one agent also checks that verification passed:

```java
event.getVisitor().getAi().ifPresent(ai -> {
    if (AiAgentId.CHATGPT_AGENT.equals(ai.getId().orElse(null))
            && AiVerificationResult.PASS.equals(ai.getVerification().getResult())) {
        // OpenAI's agent, verified
    }
});
```

## Signals and velocity

`getSignals()` holds one `EventSignalGroup` per signal group, with a getter per group (`getVpn()`, `getTor()`, `getResidentialProxy()`, `getInstrumentationDetected()` and the rest). A getter is empty when the event did not record that group: a group added after the event, or an event recorded before groups were kept. `EventSignalGroup.getResult()` is one of the `CheckResult` constants:

| Result | Meaning |
| --- | --- |
| `CheckResult.FOUND` | At least one signal in the group counts. `getFired()` lists them, each an `EventFiredSignal` with `getSignal()`, `getWeight()` and `getConfidence()`, and the group's `getConfidence()` is the strongest among them. |
| `CheckResult.NOT_FOUND` | The group ran and no signal counts. It does not mean proven absent. `isPartial()` is true when the group was answered with part of what it reads. |
| `CheckResult.NOT_CHECKED` | The group could not run on this event. `getReason()` says why, such as `CheckReason.NO_HISTORY` or `CheckReason.NOT_SUPPORTED`; new reasons may appear, so keep a default branch. |

```java
event.getSignals().flatMap(EventSignals::getVpn).ifPresent(vpn -> {
    if (CheckResult.FOUND.equals(vpn.getResult())) {
        // a VPN: vpn.getFired() says which signals counted, and their weights
    } else if (CheckResult.NOT_CHECKED.equals(vpn.getResult())) {
        // unknown either way: vpn.getReason() says why
    }
});
```

The score is the sum of every fired weight, up to 65,535. A group the API adds after this SDK was released is kept in `EventSignals.getOther()`, and `asMap()` and `get(group)` (such as `get(Signal.VPN)`) cover every recorded group, known or not. `EventSignals.GROUPS` lists the groups this version has a getter for.

`getVelocity()` counts identifications in the last five minutes, hour and day, the event included, within the event's project, environment and platform. It has three windows, `getMinutes5()`, `getHours1()` and `getHours24()`, and each `EventVelocityWindow` has four counts: `getEvents()` for this visitor (an install, in an app), `getIpEvents()` for this address, by any visitor, `getDistinctNetworks()` for the distinct networks (an IPv4 /24 or an IPv6 /40) this visitor came from, this request's included, and `getDistinctCountries()` for the distinct countries. The distinct counts are exact to the minute, while the hour and day counts of events are bucketed and can cover up to five minutes or an hour more. Distinct networks stop at 48, meaning 48 or more, and can rarely be one low; distinct countries stop at 16, meaning 16 or more. A dual-stack visitor that moves between IPv4 and IPv6, or one behind a relay that rotates exits, counts each network. A count that was not counted is empty, never zero.

```java
int recent = event.getVelocity()
        .flatMap(velocity -> velocity.getMinutes5().getEvents()).orElse(0);
int networksToday = event.getVelocity()
        .flatMap(velocity -> velocity.getHours24().getDistinctNetworks()).orElse(0);
```

## Blocking and non-blocking reads

`get` and `list` block the calling thread until the API answers. Never call them from an event loop (WebFlux, Vert.x, Netty handlers). Use `getAsync` and `listAsync` there instead: they return a `CompletableFuture` that completes from the HTTP client's own threads, exceptionally with the same exceptions the blocking methods throw, and cancelling one abandons the call.

```java
Mono<EventRead> read = Mono.fromFuture(() -> fingerly.events().getAsync(requestId));
```

## Deadlines, limits and connections

`timeout()` bounds the whole exchange, including receiving the body. That takes a little care on the JVM: the timeout on an `HttpRequest` elapses only until the response headers arrive, so a server that sent headers and then trickled would otherwise hold the call open. The SDK enforces its own deadline instead, and on expiry abandons the call and closes its connection, on every JDK from 11. `FingerlyProxy` bounds its upstream call the same way.

An answer larger than 4 MiB is refused rather than buffered: the client throws `FingerlyException`, the proxy answers 502. A gzip or deflate answer is decoded.

Every client and proxy in a process shares one HTTP/1.1 connection pool, so building one per request still reuses connections. The pool is replaced every two minutes so DNS changes are picked up; a request in flight finishes on the connection it started on. Before JDK 21 a replaced pool cannot be closed and keeps its idle connections until the JDK's keep-alive timeout (20 minutes by default), so there it is replaced every 20 minutes instead. There is no cookie jar. Pass `httpClient()` to use your own client instead; it must be built with `HttpClient.Redirect.NEVER` (the JDK default). `FingerlyProxy` refuses any other redirect policy when it is built, since every upstream call carries the proxy key.

## Errors

Every exception is unchecked and derives from `FingerlyException`, so reading an event does not force a `throws` clause through call sites that only pass the result along.

```java
try {
    event = fingerly.events().get(requestId).getEvent();
} catch (FingerlyApiException e) {
    if (e.isPending()) return "retry";       // not decided yet: read again after e.getRetryAfter() seconds
    if (e.isEventNotFound()) return "refuse"; // never issued, or past retention
    throw e;
}
```

| Exception | Thrown when |
| --- | --- |
| `FingerlyApiException` | Every non-2xx answer, redirects included. Carries `getStatus()`, and optional `getCode()`, `getDetails()`, `getRequestId()` and `getRetryAfter()`: the seconds `Retry-After` asked for, or null. |
| `FingerlyTimeoutException` | A deadline passed. |
| `FingerlyConnectionException` | The API is unreachable. |

The secret key is stripped from every field of a `FingerlyApiException`, and a response body is never echoed, not even in a cause.

A read answers `404` with one of two codes, each with its own check:

| Check | Code | Meaning |
| --- | --- | --- |
| `isPending()` | `event_pending` | The request id was accepted and the event is still being recorded. Nothing is decided yet: read again after `getRetryAfter()` seconds (the API sends `Retry-After: 2`), or verify asynchronously. Do not treat it as fraud. |
| `isEventNotFound()` | `event_not_found` | The request id was never issued, or the event is past retention. |

The client never retries by itself.

No SDK object prints a credential: `toString()` shows `[redacted]` in place of every key.

## Unscored events

`EventObject.getRisk()` is empty when the event was not scored, and `getSignals()` is empty with it. Never read an empty risk as a score of zero: a visitor about whom nothing fired scores 0, while an event that was never scored has no score at all.

```java
Optional<EventRisk> risk = event.getRisk();
if (risk.isEmpty()) {
    // Decide on something else; do not treat it as clean.
}
```

`getRaw()` keeps what arrived as a Jackson tree, so a key the API adds later is reachable without an SDK upgrade: `EventRead.getRaw()` and `EventList.getRaw()` the whole body, `EventObject.getRaw()` the event object itself. `getRawJson()` is the same as text.

**Spring Boot 4 serializes controller results with Jackson 3**, which cannot write the Jackson 2 `JsonNode` this SDK returns: returning `event.getRaw()` from a controller writes the node's accessors instead of the event. Return `getRawJson()` (or `WebhookEvent.getDataJson()`, `FingerlyApiException.getDetailsJson()`) with a JSON content type instead.

## Read an event you just identified

An event is usually readable as soon as identification answers. If it is still being recorded, the read throws a `FingerlyApiException` whose `isPending()` is true and whose `getRetryAfter()` says when to read again:

```java
EventRead read;
try {
    read = fingerly.events().get(requestId);
} catch (FingerlyApiException e) {
    if (!e.isPending()) throw e;
    // Not recorded yet, so nothing is decided: read again after
    // e.getRetryAfter() seconds (2 when null), or verify asynchronously.
    return "retry";
}
```

Retry a pending read a bounded number of times, for example from a scheduled job; never sleep on an event loop. `isEventNotFound()` means a request id that was never issued, or one past retention, and is never pending.

The archived document arrives moments after the event itself, so check `EventRead.hasDocument()` rather than assuming it is there, and read `getDocument()` for the allow-listed archived `JsonNode` (`risk`, `attestation`, `ip_network` and `velocity`, with no raw signals, user agent or address); it is null until then. `getConsumedAt()` is when the event was first consumed, empty while it has not been. When a submission is unidentifiable (such as insufficient entropy, a genuine embedded WebView, or an unmatched high-risk Web payload), `getEvent().getVisitor().isIdentifiable()` is false and `getId()` is empty.

## Named values

The string fields with a fixed set of values have a class of constants each, holding the exact strings the API sends. The accessors stay plain strings, so a value the server adds after this SDK was released still reads normally: compare with `equals` or `switch`, and keep a default branch.

| Constants | Values of |
| --- | --- |
| `Signal` | `EventFiredSignal.getSignal()` (signals, such as `Signal.VPN_PUBLIC`), the keys of `EventSignals.asMap()` (groups, such as `Signal.VPN`), and the archived document's `risk.triggers[].signal` |
| `SuspectLevel` | `EventRisk.getLevel()` and `EventListParams.Builder.level()` |
| `Confidence` | `EventSignalGroup.getConfidence()` and `EventFiredSignal.getConfidence()` |
| `CheckResult`, `CheckReason` | `EventSignalGroup.getResult()`, `getReason()`. `getReason()` can carry a reason added later, so keep a default branch |
| `EventState`, `StateReason`, `Environment` | `EventObject.getState()`, `getStateReason()`, `getEnvironment()` |
| `Platform`, `DeviceKind`, `OperatingSystem` | `EventDevice.getPlatform()`, `getKind()`, `getOs()` |
| `Browser` | `EventDeviceAgent.getName()`, which names apps, crawlers, AI agents and tools too, so keep a default branch |
| `SdkPlatform` | `EventSdk.getPlatform()` |
| `Anonymity` | `EventNetwork.getAnonymity()` |
| `VisitorKind` | `EventVisitor.getKind()` and `EventListParams.Builder.kind()` |
| `AiAgentId`, `AiProvider` | `AiAgent.getId()` (and `EventListParams.Builder.aiAgent()`), `getProvider()` (and `EventListParams.Builder.aiProvider()`) |
| `AiPurpose`, `AiRuntime` | `AiAgent.getPurpose()` (and `EventListParams.Builder.aiPurpose()`), `getRuntime()` |
| `AiVerificationMethod`, `AiVerificationResult` | `AiVerification.getMethod()`, `getResult()` |
| `AttestationState`, `AttestationStatus`, `AttestSkippedReason` | the archived document's `attestation.state`, `attestation.status` and `attestation.attest_skipped` |
| `VerifyReason` | `VerifyResult.getReason()` |
| `RiskSource` | The archived document's `risk.source` |
| `RateLimitScope` | `FingerlyApiException.getRateLimitScope()`, and `Refusal.getScope()` |
| `WebhookEventType`, `WebhookEnvironment` | `WebhookEvent.getType()`, `getEnvironment()` |
| `RefusalReason` | `Refusal.getReason()` |
| `BillingStatus` | `previous_status` and `current_status` in a `billing.status_changed` webhook |

```java
boolean suppressed = event.getSignals()
        .flatMap(signals -> signals.get(Signal.FINGERPRINT_SUPPRESSED))
        .map(group -> CheckResult.FOUND.equals(group.getResult()))
        .orElse(false);
```

## Verify a backend action

Send the request id from the browser or app to your backend and verify it there with a server-only key. `fingerly.events().verify(requestId, options)` reads the event and checks, in this order, stopping at the first that fails:

1. `not_found`: no event has this request id (never issued, or past retention).
2. `too_old`: the event's `occurred_at` is older than `maxAgeSeconds` (300 by default).
3. `tag_mismatch`: a `tag` was set and the event's tag is not exactly it. An untagged event never matches.
4. `unidentifiable`: the event's `visitor.identifiable` is false.
5. `unscored`: the event's `risk` is null.
6. `already_consumed`: every check passed, but another call consumed the event first.

It consumes the event last, only when every other check passes, so one event backs one decision: a second verify of the same request id answers `already_consumed`. `VerifyOptions.builder().consume(false)` skips the consume. `getReason()` is one of the `VerifyReason` constants (`VerifyReason.OK`, `""`, when `isOk()`), and `getEvent()` is the event object read (null only for `not_found`). An answer that is not the documented event read, such as one missing `occurred_at`, is a `FingerlyException`, and nothing is consumed.

`verify` never looks at the score, level or signals: that policy stays with you, applied after `isOk()`.

```java
import io.fingerly.server.CheckResult;
import io.fingerly.server.EventObject;
import io.fingerly.server.EventSignals;
import io.fingerly.server.SuspectLevel;
import io.fingerly.server.VerifyOptions;
import io.fingerly.server.VerifyResult;

VerifyResult result;
try {
    result = fingerly.events().verify(requestId,
            VerifyOptions.builder().tag("checkout").maxAgeSeconds(120).build());
} catch (FingerlyApiException e) {
    if (e.isPending()) return "retry"; // not decided yet: read again after e.getRetryAfter() seconds
    throw e;
}
if (!result.isOk()) {
    return "refuse"; // result.getReason() says which check failed
}
EventObject event = result.getEvent();
boolean high = SuspectLevel.HIGH.equals(event.getRisk().orElseThrow().getLevel());
boolean attestationFailed = event.getSignals()
        .flatMap(EventSignals::getAttestationFailed)
        .map(group -> CheckResult.FOUND.equals(group.getResult()))
        .orElse(false);
if (high || attestationFailed) {
    return "refuse";
}
```

`verify(requestId)` uses the defaults, and `verifyAsync` returns a `CompletableFuture` for non-blocking code. Invalid options (a `maxAgeSeconds` that is not positive, or an empty `tag`) throw `IllegalArgumentException` at `build()`, before any request. Any other error, `event_pending` included, is thrown as from `get`. A pending event (`isPending()`) is not a verdict: retry after `getRetryAfter()` seconds or verify asynchronously, rather than refusing the action.

To consume an event yourself, call `fingerly.events().consume(requestId)` (or `consumeAsync`). The first call returns a `ConsumeResult` with `getConsumedAt()` and `isFirst()`; every later one throws `EventAlreadyConsumedException`, a `FingerlyApiException` with status `409`, code `event_already_consumed` and `getConsumedAt()`. Consumes are never retried.

Do not authorize an action using scores or visitor identifiers supplied by the browser. Tags correlate events; they do not replace your application's authentication. Never put a personal identifier (user ID, email, install ID or advertising ID) in a tag: the server keeps tags in long-lived rollups.

## DeviceCheck bits on iOS

For an iOS identification whose App Attest evidence carried an Apple DeviceCheck token, Fingerly holds two tokens for one hour, one to read and one to write the device's two bits, and your backend spends each once. The bits survive a reinstall, and they mean what you decide.

Apple treats each token as single-use, so one identification supports one read and one write. A "check, then mark" flow such as a once-per-device free trial does both on the identification that asks for the trial:

1. Query the bits. If they say the device already had a trial, refuse it.
2. Otherwise grant the trial and record the grant in your own data, then write the bit with the same request ID. Until the write lands, your own record is what stops a second trial.

```java
import io.fingerly.server.DeviceCheckBits;
import io.fingerly.server.DeviceCheckWrite;
import io.fingerly.server.FingerlyApiException;

try {
    DeviceCheckBits bits = fingerly.deviceCheck().query(requestId);
    if (bits.isFound() && bits.getBit0()) {
        return "offer-paid-plan";
    }
} catch (FingerlyApiException e) {
    if (!e.isDeviceCheckNotHeld() && !e.isDeviceCheckSpent()) throw e;
    // No token for this event: decide without the bits.
}
trials.grant(accountId, event.getVisitor().getId().orElseThrow());
// Then mark the device, on the same identification.
fingerly.deviceCheck().write(requestId, DeviceCheckWrite.builder().bit0(true).build());
```

`queryAsync` and `writeAsync` return a `CompletableFuture` for non-blocking code. A write names `bit0`, `bit1` or both; `DeviceCheckWrite.builder().build()` with neither throws `IllegalArgumentException`.

The SDK retries a call, with the identical request, only after a `503` or a transport failure, up to twice. The API keeps a token after such an answer only for a retry of the same request: a second read, or a write with other bits, on that event answers `409 device_check_spent`. Errors arrive as `FingerlyApiException`: `isDeviceCheckNotHeld()` (`404`), `isDeviceCheckSpent()`, `isDeviceCheckBusy()`, `isCredentialUnavailable()` (`409`), `isBitsRequired()`, `isAppleRejected()` (`422`, with Apple's status in `getAppleStatus()`) and `isDeviceCheckUnavailable()` (`503`). Never rely on the bits as the only fraud check, and give customers a way to have them reset.

## Verify webhooks

The example under [Getting started](#getting-started) verifies and parses a delivery.

Verify the exact raw bytes before parsing them. Signatures cover the timestamp and body. The default replay tolerance is five minutes; persist processed `getId()` values to deduplicate deliveries. During signing-secret rotation, any matching signature in the comma-separated header is accepted; at most 32 are read. Malformed or missing input is a false result, never an exception.

`Webhooks.parse` types the data by the event type. `identification.completed` and `visitor.suspect` carry the event object, the same as `get` returns it, in `getEvent()`; `identification.refused` carries a `Refusal` in `getRefusal()`, with `getRequestId()`, `getSdkKeyId()`, `getProjectId()` (empty when the refused request named no key that exists), `getReason()`, `getStatus()`, `getRetryAfterSeconds()`, `getScope()` and `getSuppressed()`. Every other type leaves its data as a `JsonNode` in `getData()`, so a new event type needs no SDK upgrade; `getData()` and `getDataJson()` hold the data as sent for every type. A delivery whose data is not the shape its type documents is a `FingerlyException`.

An event with a high risk level is sent as both `identification.completed` and `visitor.suspect`, with the same data, so subscribe an endpoint to only one of the two.

```java
WebhookEvent delivery = Webhooks.parse(body);
switch (delivery.getType()) {
    case WebhookEventType.VISITOR_SUSPECT:
        review(delivery.getEvent().orElseThrow());
        break;
    case WebhookEventType.IDENTIFICATION_REFUSED:
        alert(delivery.getRefusal().orElseThrow().getReason());
        break;
    default:
        break; // a type added later: acknowledge it and move on
}
```

## First-party proxy

Content blockers refuse browser requests to third-party APIs, and a refused identification is a visitor never identified. Create a proxy in the dashboard (**Integration > Proxy keys**) and mount it at the path it issued, such as `/k7x2qm4a`, and those requests become first-party. The proxy key is what lets that hop declare the visitor's real address, origin and user agent; a public key alone never can, so nobody can spoof them.

`FingerlyProxy` holds every decision and speaks to no server API. One of the adapters mounts it.

```java
FingerlyProxy proxy = FingerlyProxy.builder()
    .proxyKey(System.getenv("FINGERLY_PROXY_KEY"))
    .path("/k7x2qm4a")
    .clientIp(request -> request.header("CF-Connecting-IP") != null
        ? request.header("CF-Connecting-IP")
        : request.remoteAddress())
    .build();
```

> **`clientIp` is the one thing you must get right.** Take the header your CDN or load balancer sets when it is there, and the connection's peer address otherwise. Trust that header only when traffic can reach your server through nothing but that CDN or load balancer. Never read the left-most `X-Forwarded-For` value: the visitor writes it.

`clientIp` must return exactly one IPv4 or IPv6 address. Anything else (null, empty, a list, a port, a host name) is a configuration error: the request is refused with a 500 saying "The client IP callback returned no valid address", nothing is sent upstream, and the mistake is logged once.

Set `path` in every setup, as the examples below do. The servlet filters accept a proxy without one where the container maps only that path to the filter, but then the container decides what reaches it, including paths it normalises, such as a trailing slash or a dot segment. With `path` set, the proxy compares the raw path itself and answers near misses with its own uncacheable `404`, or passes them to the application. The WebFlux adapter, which sees every request, requires it.

`upstream(...)` changes the API origin. It takes `https://host` with an optional port and nothing else: a path, query, fragment, credentials, whitespace or control byte is refused when the proxy is built. A plain `http` upstream is refused too, except for local development with `allowInsecureLoopback(true)` and a host of `127.0.0.1`, `localhost` or `[::1]`.

Then point the browser SDK at the same path:

```ts
const fingerly = await load({ apiKey: 'fly_pk_…', endpoints: '/k7x2qm4a' })
```

### Adapters

| Stack | Artifact | Class | Registered with |
| --- | --- | --- | --- |
| [Spring Boot 3 and 4, Tomcat 10+, Jetty 11+](#spring-boot-3-and-4-tomcat-10-jetty-11) | `fingerly-server-jakarta` | `io.fingerly.server.jakarta.FingerlyProxyFilter` | A `FilterRegistrationBean` on the proxy path |
| [Spring Boot 2 and older containers](#spring-boot-2-and-older-containers) | `fingerly-server-javax` | `io.fingerly.server.javaxservlet.FingerlyProxyFilter` | The same, from the `javaxservlet` package |
| [Reactive Spring](#reactive-spring) | `fingerly-server-webflux` | `io.fingerly.server.webflux.FingerlyProxyWebFilter` | A bean (`path` is required) |
| [Other servers](#other-servers) | `fingerly-server` | `FingerlyProxy.handle` and `handleAsync` | Your own glue |

### Spring Boot 3 and 4, Tomcat 10+, Jetty 11+

<details>
<summary>Configuration</summary>

```java
import io.fingerly.server.FingerlyProxy;
import io.fingerly.server.jakarta.FingerlyProxyFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class FingerlyConfig {

    @Bean
    FingerlyProxy fingerlyProxy() {
        return FingerlyProxy.builder()
            .proxyKey(System.getenv("FINGERLY_PROXY_KEY"))
            .path("/k7x2qm4a")
            .clientIp(request -> request.header("CF-Connecting-IP") != null
                ? request.header("CF-Connecting-IP")
                : request.remoteAddress())
            .build();
    }

    @Bean
    FilterRegistrationBean<FingerlyProxyFilter> fingerlyProxyFilter(FingerlyProxy proxy) {
        FilterRegistrationBean<FingerlyProxyFilter> registration =
            new FilterRegistrationBean<>(new FingerlyProxyFilter(proxy));
        registration.addUrlPatterns("/k7x2qm4a");
        return registration;
    }
}
```

</details>

The filter is asynchronous: the container thread is released while Fingerly answers, so a slow upstream cannot occupy the container's thread pool. Spring Boot registers filters with async support; in `web.xml`, add `<async-supported>true</async-supported>` to the filter, or the thread waits up to the proxy's timeout.

With Spring Security on the classpath, its filter chain runs first and answers the proxy's path itself with `401` or `403`, because the browser carries no session or CSRF token there. Register the proxy ahead of it, here with `registration.setOrder(Ordered.HIGHEST_PRECEDENCE)`, and under WebFlux with `@Order(Ordered.HIGHEST_PRECEDENCE)` on the filter bean.

### Spring Boot 2 and older containers

The same, from `io.fingerly.server.javaxservlet`. The package is not `...javax`, because `javax` is a restricted package name on the module path.

### Reactive Spring

<details>
<summary>Configuration</summary>

```java
import io.fingerly.server.FingerlyProxy;
import io.fingerly.server.webflux.FingerlyProxyWebFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class FingerlyConfig {

    @Bean
    FingerlyProxyWebFilter fingerlyProxy() {
        return new FingerlyProxyWebFilter(FingerlyProxy.builder()
            .proxyKey(System.getenv("FINGERLY_PROXY_KEY"))
            .path("/k7x2qm4a")
            .clientIp(request -> request.header("CF-Connecting-IP") != null
                ? request.header("CF-Connecting-IP")
                : request.remoteAddress())
            .build());
    }
}
```

</details>

Nothing in the filter blocks. The body is read reactively and the upstream call runs through `FingerlyProxy.handleAsync`, so no thread waits while Fingerly answers; only starting the call runs on `boundedElastic`, for the moment it takes. A visitor who disconnects cancels the upstream call on JDK 16 and newer; before that it ends at the deadline.

### Other servers

Build a `ProxyRequest` (method, raw path, headers, body, `remoteAddress`) and write the `ProxyResponse` back. `handleAsync` returns a `CompletableFuture` that always completes normally within the timeout; cancel it when the visitor disconnects. `handle` is the same, waiting on the calling thread.

### What the proxy does

Browser and proxied native client SDKs post a single `v: 3` identification envelope to that one path, and the proxy forwards every `POST` it answers with its raw request body bytes untouched to Fingerly's one ingest URL, `https://api.fingerly.io/api/v1/ingest` (`apiVersion` changes only the version in it). Any method other than `POST` (plus `OPTIONS` when `allowedOrigins(...)` is configured) gets `405`, with `Cache-Control: no-store`. Methods are compared exactly, so `post` gets `405` too. Event reads need a secret key and stay unreachable from a browser by construction.

With `path` set, the proxy answers exactly that path, compared with the whole raw request path including any context path, case-sensitively. A trailing or doubled slash, a dot segment, percent encoding or a path parameter makes a different path: it gets `404`, or passes through to the application under a filter, as does anything under the path (including retired `/supplement` subpaths). Without `path`, it answers whatever the framework routed to it. `path` must be a plain absolute path such as `/k7x2qm4a`.

| Situation | Answer |
| --- | --- |
| Path other than the configured one | `404`, or passed through to the application under a filter |
| Method other than `POST` (or `OPTIONS` when `allowedOrigins(...)` is configured) | `405` |
| Missing `X-Api-Key`, a secret key, or a public key from a different environment than the proxy key | `401` |
| Neither an `Origin` nor a validated `X-Fingerly-SDK-Platform` | `400` (`missing_origin`) |
| Body over 1 MiB (enforced while reading rather than after buffering) | `413` |
| Upstream did not answer within `timeout()` (5 seconds by default) | `504` ("Gateway timeout") |
| Anything else: refused, reset, truncated, larger than 4 MiB, compressed in a way that cannot be decoded, a redirect (never followed), or a status outside 200 to 599 | `502` ("Bad gateway") |
| `clientIp` returns no valid address | `500` ("The client IP callback returned no valid address") |

The proxy key (`fly_px_{production|staging|development}_…`) is required: `build()` throws `IllegalArgumentException` when it is missing or malformed. On every request the caller's `X-Api-Key` must be a public key (`fly_pk_…`) from the same environment as the proxy key. Anything else, a missing header, another environment's key or a secret `fly_sk_` key, gets a plain-text `401` with `Cache-Control: no-store`, and nothing is forwarded. Upstream receives the proxy key as `X-Fingerly-Proxy-Key` and the caller's public key as `X-Api-Key`; a secret key is never sent.

Incoming headers follow the sanitize-and-restore sequence: all incoming `X-Fingerly-*`, `Cookie` and `Authorization` headers are stripped, restoring `X-Fingerly-SDK-Platform` only if it matches an exact lowercase native or bridge platform (`ios`, `android`, `react-native`, `react-native-ios`, `react-native-android`, `flutter`, `flutter-ios`, `flutter-android`, `lynx-ios`, `lynx-android`, `capacitor`, `kotlin-multiplatform`). When both `Origin` and a validated `X-Fingerly-SDK-Platform` are absent, the request is rejected locally with `400` (`missing_origin`), and `X-Fingerly-Origin` is never synthesized from `Host`, `Referer` or the request URL. A request carries one channel upstream: with an `Origin`, the proxy sends `X-Fingerly-Origin` and drops the platform header, as the API does on a direct call; without one, it sends the validated `X-Fingerly-SDK-Platform`.

Alongside verified proxy metadata (`X-Fingerly-Host` included), only `Content-Type`, `X-Api-Key`, `User-Agent`, `Idempotency-Key`, `Sec-Fetch-*`, `Sec-CH-UA-*`, `Signature`, `Signature-Input` and `Signature-Agent` (each dropped when over 4096 bytes) are forwarded; customer cookies and authorization headers never are, and a visitor header that could not be forwarded is dropped. The proxy reports itself upstream as `java/1.0.0`, which the dashboard shows per proxy.

Only `Content-Type`, `X-Request-Id`, `RateLimit-Limit`, `RateLimit-Remaining` and `Retry-After` are relayed back, plus `Cache-Control: no-store`, so nothing on the response names Fingerly. The answer is read whole before anything is relayed, so a truncated one is never passed on as a success.

Every refusal and failure answer carries `Cache-Control: no-store`. One line is logged per failure, naming only the kind of failure, never the upstream address, a stack trace or a key, to the `System.Logger` named `io.fingerly.server.FingerlyProxy` at `WARNING` (which reaches SLF4J, Logback or Log4j through their usual bridges), or to your own `log(...)` callback.

Every adapter asks `proxy.handles(path)` before reading anything. A filter may be mapped more broadly than the one path the proxy owns, and calling `handle()` to find out would have consumed a request body the application still needs.

## AI crawlers on your server

Most AI crawlers and fetchers (GPTBot and ClaudeBot fetches, for example) never run a page's JavaScript, so they never reach a browser SDK and never produce an event. `AgentSightings` sees them from your server instead: a filter reports the requests your application served, Fingerly says what sent each one, and the answers are remembered so your code can ask about a request without waiting.

The SDK never decides anything itself. It does not classify user agents, check addresses against a list or ship a list of agents, and it never filters by what the visitor claims to be. Fingerly decides; the SDK forwards raw input and remembers the answer.

```java
@Bean
AgentSightings agentSightings(FingerlyClient fingerly) {
    return AgentSightings.builder()
        .client(fingerly) // a FingerlyClient with a fly_sk_ secret key
        // One trusted address per request: your CDN's header, else the TCP peer.
        .clientIp(request -> request.header("CF-Connecting-IP") != null
            ? request.header("CF-Connecting-IP")
            : request.remoteAddress())
        .build();
}
```

`clientIp` is the same callback as the proxy's, with the same rule: exactly one IP literal from infrastructure you trust, never the left-most `X-Forwarded-For`. A request it gives no usable address for is not reported (and never refused); that is logged at most once a minute. A callback that reads only a CDN header reports nothing for requests that arrive without it, so fall back to the peer address as above.

Mount it with the filter for your stack, mapped to every path:

| Stack | Filter |
| --- | --- |
| Spring Boot 3 and 4, Tomcat 10+, Jetty 11+ | `io.fingerly.server.jakarta.FingerlyAgentSightingsFilter` |
| Spring Boot 2, Tomcat 9 and older | `io.fingerly.server.javaxservlet.FingerlyAgentSightingsFilter` |
| Reactive Spring | `io.fingerly.server.webflux.FingerlyAgentSightingsWebFilter` |
| Anything else | build a `ProxyRequest` and call `sightings.report(request, responseContentType)` after the response |

```java
@Bean
FilterRegistrationBean<FingerlyAgentSightingsFilter> agentSightingsFilter(AgentSightings sightings) {
    return new FilterRegistrationBean<>(new FingerlyAgentSightingsFilter(sightings));
}
```

### Asking about a request

`lookup` answers from memory only: it never waits on the network and never throws. It returns the remembered `AgentSighting` or `AgentSighting.UNKNOWN`, which means "serve as usual". Compare against the named constants:

```java
AgentSighting answer = filter.lookup(request); // or sightings.lookup(proxyRequest)
if (answer.isUnknown()) {
    // nothing known yet: serve as usual
} else if (VisitorKind.AI_BOT.equals(answer.getVisitorKind())) {
    answer.getAi().ifPresent(ai -> {
        if (AiPurpose.TRAINING.equals(ai.getPurpose())) {
            // for example, serve a summary instead of the full article
        }
    });
}
```

This sample is about AI traffic in general, so it decides by purpose. A rule for one agent compares `ai.getId()` with its `AiAgentId` constant and checks that `ai.getVerification().getResult()` is `AiVerificationResult.PASS`, as in [Read events](#read-events).

The first request from a crawler is always `UNKNOWN`: it is reported after its response, and the answer is remembered for the requests that follow, for as long as Fingerly allows (`getTtl()`). A request carrying `Signature` and `Signature-Input` is never remembered, so it stays `UNKNOWN` to `lookup`. A request Fingerly could not use is answered `VisitorKind.UNKNOWN` with a ttl of 0, so it is never remembered and stays `UNKNOWN` to `lookup` too; the other requests of the batch are answered as usual. `UNKNOWN`'s visitor kind is empty, so a check like the one above fails open. `getAi()` uses the same `AiAgent`, `AiAgentId`, `AiProvider`, `AiPurpose`, `AiRuntime`, `AiVerificationMethod` and `AiVerificationResult` values as events.

### Which responses are reported

By default, every response whose `Content-Type` is `text/html` or `application/xhtml+xml`, plus `/robots.txt`, `/llms.txt` and `/llms-full.txt` whatever their status and content type. Static assets, API routes and health checks are not reported. Change that with facts about your own responses, never about the visitor:

```java
AgentSightings.builder()
    .contentTypes("text/html", "text/markdown")  // replaces the default list
    .includePathPrefixes("/docs/")              // reported whatever their content type
    .excludePathPrefixes("/admin/")             // never reported; wins over everything
```

Paths are compared as plain prefixes of the whole request path, including any context path, as the proxy compares them; the query string is ignored. Media types are compared without case or parameters.

### What is sent, and what is not

Per request: the `User-Agent` as received (empty when absent), the client address in canonical form, the `Host`, the method, the `Signature`, `Signature-Input` and `Signature-Agent` headers when present, and a count of repeats. Never the path, the query string, cookies, `Authorization`, any other header, the body or the response. None of these fields is ever logged. A `User-Agent` or method over 4096 bytes is not reported, and a `Host` or `Signature` header over 4096 bytes is left out. Lengths are UTF-8 bytes as sent, so the API never refuses a batch for one request in it.

### Memory, latency and failures

- **Never in the request's way.** The filter only records the request in memory after the response is produced. One daemon thread, `fingerly-agent-sightings`, sends batches of up to 200 requests when 200 are waiting, when about 64 KiB is waiting, or 2 seconds after the oldest one, with at most one batch in flight and a 5 second deadline. The thread never keeps the JVM alive.
- **Bounded memory.** Up to 4096 remembered answers by default (about 1.5 MB), configurable with `cacheCapacity`; values above 65536 (about 25 MB) are lowered to 65536. At most 1000 requests wait to be reported, sent or not; repeats of one request are folded into a single count. When 1000 are waiting, a new request is not held and `getDroppedCount()` counts it.
- **Fails open.** A rate limit pauses reporting until its `Retry-After` (at most a day) and keeps the waiting requests; a refused key pauses it for a minute; a `422` (no request in the batch was usable) drops the batch; an unavailable API or a network failure is retried with a backoff from 1 to 60 seconds. Requests keep being served throughout, and `lookup` keeps answering from memory or `UNKNOWN`. A few lines are logged at most once a minute each, to the `System.Logger` named `io.fingerly.server.AgentSightings` at `WARNING`, or to your own `log(...)` callback.
- **Answers expire.** When Fingerly's rules change, every remembered answer is dropped.

`AgentSightings` is `AutoCloseable`. `close()` stops the thread and sends what is waiting, within the same 5 second deadline per batch; a second or concurrent call returns at once. Spring calls it for an `AgentSightings` `@Bean` when the context closes, after the web server has stopped taking requests. Without Spring, close it on shutdown, or the requests still waiting when the process exits are never reported:

```java
Runtime.getRuntime().addShutdownHook(new Thread(sightings::close));
```

In a short-lived runtime, call `flush()` before the invocation ends; it sends everything waiting and returns once the buffer is empty or Fingerly has asked to wait. Build one `AgentSightings` per process: each owns a thread until it is closed. The raw call is `fingerly.agents().reportSightings(...)`; an answer it cannot read in full comes back as `AgentSighting.UNKNOWN` in its place.

## Development and release preparation

```sh
./gradlew build                                        # compile, test (Spring 5.3 and 7), javadoc, jars
FINGERLY_CONTRACT_DIR=../../contract java tools/SyncContract.java
```

The build runs on a Java 17 toolchain and emits Java 11 bytecode with `--release`, so a method that exists only on a newer JDK cannot slip in unnoticed. Warnings are errors: a warning the SDK ships is one its users cannot fix.

The vendored synthetic contract snapshot makes tests independent of sibling repositories. Its hashes are checked by `ContractTest`, so there is no separate check step. Never put production secrets in fixtures.

<details>
<summary>Source structure</summary>

`FingerlyClient` holds the options; `EventsService` owns the reads and the list filters, and `EventRead`, `EventList` and `EventListParams` are what they speak in. `EventObject` is the one event shape, with a class per group (`EventPage`, `EventVisitor`, `EventRisk`, `EventSignals` with its `EventSignalGroup` and `EventFiredSignal`, `EventDevice`, `EventDeviceAgent`, `EventSdk`, `EventNetwork`, `EventAsn`, `EventLocation`, `EventVelocity` and `EventVelocityWindow`); `Shape` checks every answer against it before Jackson binds it. It also verifies and consumes events, with `VerifyOptions`, `VerifyResult`, `ConsumeResult` and `EventAlreadyConsumedException`. `DeviceCheckService` spends an event's DeviceCheck token, with `DeviceCheckBits`, `DeviceCheckWrite` and `DeviceCheckWriteResult`. `Webhooks` verifies signatures and parses deliveries into `WebhookEvent`, with `Refusal` for refused identifications. `FingerlyProxy` holds every proxy decision, with `ProxyRequest` and `ProxyResponse` as the neutral shapes the adapters translate to. `SharedHttp` is the process-wide connection pool, `BoundedBody` reads every answer within its limit, and `Deadlines` is the one timer thread behind every deadline. `Keys` validates every caller-supplied option before any network access, and `Json` keeps the Jackson configuration in one place so a caller's own `ObjectMapper` cannot change how responses are read.

</details>

## Requirements

- Java 11 or newer, and Kotlin and Scala through the same artifacts. CI builds on Java 17 and 21.
- The only runtime dependency is `jackson-databind`.
- Servlet APIs and Spring are `provided` by your container, for the adapter artifacts.

## Documentation

- [Java SDK guide](https://docs.fingerly.io/docs/sdks/java)
- [Reading events](https://docs.fingerly.io/docs/reading-events) and [Webhooks](https://docs.fingerly.io/docs/webhooks)
- [Proxy integrations](https://docs.fingerly.io/docs/proxy-integrations)
- [API reference](https://docs.fingerly.io/reference/overview)

## Help

Open an issue on this repository, or write to [support@fingerly.io](mailto:support@fingerly.io). Security issues: [security@fingerly.io](mailto:security@fingerly.io).

## Licence

Apache-2.0. See [LICENSE](https://github.com/fingerly-io/sdk-java/blob/main/LICENSE).
