package com.santosschein.app.domain.model;

import java.util.Collections;
import java.util.List;

import lombok.Getter;

/**
 * Uma pagina do historico de acessos.
 */
@Getter
public final class AccessLogPage {

    private final List<AccessLog> items;
    private final int page;
    private final long totalElements;
    private final int totalPages;

    public AccessLogPage(List<AccessLog> items, int page, long totalElements, int totalPages) {
        this.items = items == null ? Collections.emptyList() : Collections.unmodifiableList(items);
        this.page = page;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
    }

    public boolean hasNext() {
        return page + 1 < totalPages;
    }
}
