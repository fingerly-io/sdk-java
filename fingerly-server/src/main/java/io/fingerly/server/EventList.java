package io.fingerly.server;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/** One page of events from {@link EventsService#list(EventListParams)}, newest first. */
public final class EventList {

    @JsonProperty("rows")
    private List<EventObject> rows;

    @JsonProperty("page")
    private int page;

    @JsonProperty("page_size")
    private int pageSize;

    @JsonIgnore
    private transient JsonNode raw;

    @JsonIgnore
    private transient String rawJson;

    EventList() {}

    static void check(Shape shape) {
        shape.list("rows", EventObject::check).integer("page").integer("page_size");
    }

    /** Checks and binds a whole event list body. */
    static EventList from(byte[] body) {
        JsonNode tree = Json.tree(body);
        EventList list = Json.convert(tree, EventList.class, EventList::check);
        list.raw = tree;
        list.rawJson = new String(body, StandardCharsets.UTF_8);
        JsonNode rows = tree.get("rows");
        for (int i = 0; i < list.rows.size(); i++) {
            list.rows.get(i).attach(rows.get(i), null);
        }
        return list;
    }

    /** The events on this page. Never null; possibly empty. */
    public List<EventObject> getRows() {
        return rows == null ? Collections.emptyList() : Collections.unmodifiableList(rows);
    }

    /** The one-based page number returned. */
    public int getPage() {
        return page;
    }

    /** Rows per page the server applied. */
    public int getPageSize() {
        return pageSize;
    }

    /** The response body exactly as it arrived. */
    public JsonNode getRaw() {
        return raw;
    }

    /**
     * The response body as the JSON text it arrived as.
     *
     * <p>{@link #getRaw()} is a Jackson 2 {@code JsonNode}. Spring Boot 4
     * serializes controller results with Jackson 3, which does not know that
     * type and writes its accessors instead of the JSON, so return or embed
     * this string rather than the node.
     */
    public String getRawJson() {
        return rawJson;
    }

    @Override
    public String toString() {
        return "EventList[page=" + page + ", pageSize=" + pageSize + ", rows=" + getRows().size() + "]";
    }
}
