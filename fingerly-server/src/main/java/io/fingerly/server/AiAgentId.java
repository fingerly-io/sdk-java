package io.fingerly.server;

/**
 * The {@link AiAgent#getId()} values, as the exact strings the API sends. Each
 * names one agent; its display name is {@link AiAgent#getName()}. The API can
 * add values, so compare against these rather than assume the list is
 * complete.
 *
 * <p>An identifier is the agent's claim. A decision to let an agent in also
 * checks that {@link AiVerification#getResult()} is
 * {@link AiVerificationResult#PASS}.
 */
public final class AiAgentId {

    private AiAgentId() {}

    /** GPTBot, from {@link AiProvider#OPENAI}. */
    public static final String GPTBOT = "gptbot";

    /** OAI-SearchBot, from {@link AiProvider#OPENAI}. */
    public static final String OAI_SEARCHBOT = "oai-searchbot";

    /** ChatGPT-User, from {@link AiProvider#OPENAI}. */
    public static final String CHATGPT_USER = "chatgpt-user";

    /** ChatGPT agent, from {@link AiProvider#OPENAI}. */
    public static final String CHATGPT_AGENT = "chatgpt-agent";

    /** Claude-Agent, from {@link AiProvider#ANTHROPIC}. */
    public static final String CLAUDE_AGENT = "claude-agent";

    /** Claude-User, from {@link AiProvider#ANTHROPIC}. */
    public static final String CLAUDE_USER = "claude-user";

    /** Claude-SearchBot, from {@link AiProvider#ANTHROPIC}. */
    public static final String CLAUDE_SEARCHBOT = "claude-searchbot";

    /** ClaudeBot, from {@link AiProvider#ANTHROPIC}. */
    public static final String CLAUDEBOT = "claudebot";

    /** Claude-Web, from {@link AiProvider#ANTHROPIC}. */
    public static final String CLAUDE_WEB = "claude-web";

    /** Anthropic-AI, from {@link AiProvider#ANTHROPIC}. */
    public static final String ANTHROPIC_AI = "anthropic-ai";

    /** Google-Agent, from {@link AiProvider#GOOGLE}. */
    public static final String GOOGLE_AGENT = "google-agent";

    /** Google-NotebookLM, from {@link AiProvider#GOOGLE}. */
    public static final String GOOGLE_NOTEBOOKLM = "google-notebooklm";

    /** Gemini-Deep-Research, from {@link AiProvider#GOOGLE}. */
    public static final String GEMINI_DEEP_RESEARCH = "gemini-deep-research";

    /** Google-CloudVertexBot, from {@link AiProvider#GOOGLE}. */
    public static final String GOOGLE_CLOUDVERTEXBOT = "google-cloudvertexbot";

    /** Perplexity-User, from {@link AiProvider#PERPLEXITY}. */
    public static final String PERPLEXITY_USER = "perplexity-user";

    /** PerplexityBot, from {@link AiProvider#PERPLEXITY}. */
    public static final String PERPLEXITYBOT = "perplexitybot";

    /** Meta-ExternalFetcher, from {@link AiProvider#META}. */
    public static final String META_EXTERNALFETCHER = "meta-externalfetcher";

    /** Meta-ExternalAgent, from {@link AiProvider#META}. */
    public static final String META_EXTERNALAGENT = "meta-externalagent";

    /** Meta-WebIndexer, from {@link AiProvider#META}. */
    public static final String META_WEBINDEXER = "meta-webindexer";

    /** Amzn-User, from {@link AiProvider#AMAZON}. */
    public static final String AMZN_USER = "amzn-user";

    /** Amzn-SearchBot, from {@link AiProvider#AMAZON}. */
    public static final String AMZN_SEARCHBOT = "amzn-searchbot";

    /** Amazonbot, from {@link AiProvider#AMAZON}. */
    public static final String AMAZONBOT = "amazonbot";

    /** MistralAI-User, from {@link AiProvider#MISTRAL_AI}. */
    public static final String MISTRALAI_USER = "mistralai-user";

    /** DuckAssistBot, from {@link AiProvider#DUCKDUCKGO}. */
    public static final String DUCKASSISTBOT = "duckassistbot";

    /** Bytespider, from {@link AiProvider#BYTEDANCE}. */
    public static final String BYTESPIDER = "bytespider";

    /** CCBot, from {@link AiProvider#COMMON_CRAWL}. */
    public static final String CCBOT = "ccbot";

    /** YouBot, from {@link AiProvider#YOU_COM}. */
    public static final String YOUBOT = "youbot";

    /** Diffbot, from {@link AiProvider#DIFFBOT}. */
    public static final String DIFFBOT = "diffbot";

    /** Cohere-AI, from {@link AiProvider#COHERE}. */
    public static final String COHERE_AI = "cohere-ai";

    /** Timpibot, from {@link AiProvider#TIMPI}. */
    public static final String TIMPIBOT = "timpibot";

    /** Omgili, from {@link AiProvider#WEBZ_IO}. */
    public static final String OMGILI = "omgili";

    /** ImagesiftBot, from {@link AiProvider#IMAGESIFT}. */
    public static final String IMAGESIFTBOT = "imagesiftbot";

    /** AI2Bot, from {@link AiProvider#ALLEN_INSTITUTE_FOR_AI}. */
    public static final String AI2BOT = "ai2bot";

    /** Browserbase, from {@link AiProvider#BROWSERBASE}: the hosted browser platform itself. */
    public static final String BROWSERBASE = "browserbase";

    /** Anchor Browser, from {@link AiProvider#ANCHOR_BROWSER}: the hosted browser platform itself. */
    public static final String ANCHOR_BROWSER = "anchor-browser";
}
