package io.fingerly.server;

/**
 * The {@link AiAgent#getProvider()} values, as the exact strings the API
 * sends. Each names the company that operates an agent; its display name is
 * {@link AiAgent#getProviderName()}. The API can add values, so compare
 * against these rather than assume the list is complete.
 */
public final class AiProvider {

    private AiProvider() {}

    /** OpenAI. */
    public static final String OPENAI = "openai";

    /** Anthropic. */
    public static final String ANTHROPIC = "anthropic";

    /** Google. */
    public static final String GOOGLE = "google";

    /** Perplexity. */
    public static final String PERPLEXITY = "perplexity";

    /** Meta. */
    public static final String META = "meta";

    /** Amazon. */
    public static final String AMAZON = "amazon";

    /** Mistral AI. */
    public static final String MISTRAL_AI = "mistral-ai";

    /** DuckDuckGo. */
    public static final String DUCKDUCKGO = "duckduckgo";

    /** ByteDance. */
    public static final String BYTEDANCE = "bytedance";

    /** Common Crawl. */
    public static final String COMMON_CRAWL = "common-crawl";

    /** You.com. */
    public static final String YOU_COM = "you-com";

    /** Diffbot. */
    public static final String DIFFBOT = "diffbot";

    /** Cohere. */
    public static final String COHERE = "cohere";

    /** Timpi. */
    public static final String TIMPI = "timpi";

    /** Webz.io. */
    public static final String WEBZ_IO = "webz-io";

    /** ImageSift. */
    public static final String IMAGESIFT = "imagesift";

    /** Allen Institute for AI. */
    public static final String ALLEN_INSTITUTE_FOR_AI = "allen-institute-for-ai";

    /** Browserbase. */
    public static final String BROWSERBASE = "browserbase";

    /** Anchor Browser. */
    public static final String ANCHOR_BROWSER = "anchor-browser";
}
