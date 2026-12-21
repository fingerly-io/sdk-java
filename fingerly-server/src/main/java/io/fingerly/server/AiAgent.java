package io.fingerly.server;

import java.util.Optional;

/**
 * The AI agent behind an event whose {@link EventVisitor#getKind()} is
 * {@link VisitorKind#AI_BOT}, or behind an agent sighting.
 *
 * <p>The verification result is {@link AiVerificationResult#PASS} (confirmed
 * to come from the operator it names), {@link AiVerificationResult#FAIL} (the
 * name is borrowed: the request did not come from that operator) or
 * {@link AiVerificationResult#NOT_ATTEMPTED} with method
 * {@link AiVerificationMethod#NONE} (it could not be confirmed; the name is
 * only the client's claim). The method names which check confirmed it.
 *
 * <p>Code compares {@link #getId()} with {@link AiAgentId} and
 * {@link #getProvider()} with {@link AiProvider}; {@link #getName()} and
 * {@link #getProviderName()} are display text and can change. The identifier
 * is the agent's claim, so a decision to let an agent in also checks that the
 * verification result is {@link AiVerificationResult#PASS}:
 *
 * <pre>{@code
 * event.getVisitor().getAi().ifPresent(ai -> {
 *     if (AiAgentId.CHATGPT_AGENT.equals(ai.getId().orElse(null))
 *             && AiVerificationResult.PASS.equals(ai.getVerification().getResult())) {
 *         // OpenAI's agent, verified
 *     }
 * });
 * }</pre>
 *
 * <p>{@link #getId()}, {@link #getProvider()}, {@link #getPurpose()},
 * {@link #getRuntime()} and the verification values are plain strings, so a
 * value the API adds later still decodes.
 *
 * <p>No getter of an {@code AiAgent} you are handed returns null. An event
 * whose agent lacks a field the API always sends is refused as a whole; a
 * sighting answer is lenient, and {@link AgentSighting#getAi()} is then empty.
 * {@link #getId()} and {@link #getProvider()} are empty when the agent did
 * not name itself.
 */
public final class AiAgent {

    private String id;
    private String name;
    private String provider;
    private String providerName;
    private String purpose;
    private String runtime;
    private boolean declared;
    private AiVerification verification;

    AiAgent() {}

    /** The keys an event's {@code visitor.ai} always carries. */
    static void check(Shape shape) {
        shape.nullableText("id")
                .text("name")
                .nullableText("provider")
                .text("provider_name")
                .text("purpose")
                .text("runtime")
                .bool("declared")
                .object("verification", verification -> verification.text("method").text("result"));
    }

    /**
     * The agent when it carries every field the API always sends, otherwise
     * null, so no caller ever reads a null from one.
     */
    static AiAgent complete(AiAgent ai) {
        if (ai == null || ai.name == null || ai.providerName == null || ai.purpose == null
                || ai.runtime == null || ai.verification == null
                || ai.verification.getMethod() == null || ai.verification.getResult() == null) {
            return null;
        }
        return ai;
    }

    /**
     * The agent identifier, such as {@code chatgpt-agent} or {@code gptbot};
     * see {@link AiAgentId}. This is what code compares. Present exactly when
     * {@link #isDeclared()} is true. It names the agent's claim, so a decision
     * to let the agent in also checks {@link #getVerification()}.
     */
    public Optional<String> getId() {
        return Optional.ofNullable(id);
    }

    /**
     * The agent's display name, such as {@code ChatGPT agent} or
     * {@code GPTBot}. Display text for people; compare {@link #getId()}
     * instead.
     */
    public String getName() {
        return name;
    }

    /**
     * The identifier of the company that operates the agent, such as
     * {@code openai}, {@code anthropic} or {@code google}; see
     * {@link AiProvider}. This is what code compares. Present exactly when
     * {@link #isDeclared()} is true.
     */
    public Optional<String> getProvider() {
        return Optional.ofNullable(provider);
    }

    /**
     * The display name of the company that operates the agent, such as
     * {@code OpenAI} or {@code Mistral AI}. Display text for people; compare
     * {@link #getProvider()} instead.
     */
    public String getProviderName() {
        return providerName;
    }

    /**
     * What the operator says the traffic is for: {@code training},
     * {@code search}, {@code user_fetch} or {@code agent}. See {@link AiPurpose}.
     */
    public String getPurpose() {
        return purpose;
    }

    /**
     * Where the agent runs: {@code provider_cloud}, {@code hosted_browser} or
     * {@code user_device}. See {@link AiRuntime}.
     */
    public String getRuntime() {
        return runtime;
    }

    /** True when the agent named itself. */
    public boolean isDeclared() {
        return declared;
    }

    /** How the agent's claimed identity was checked, and what that found. */
    public AiVerification getVerification() {
        return verification;
    }

    @Override
    public String toString() {
        return "AiAgent[id=" + id + ", name=" + name + ", provider=" + provider + ", purpose=" + purpose + "]";
    }
}
