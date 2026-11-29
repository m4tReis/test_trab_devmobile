package com.santosschein.app.presentation.admin.accesslogs;

import com.santosschein.app.core.error.AppError;
import com.santosschein.app.domain.model.AccessLog;

import java.util.Collections;
import java.util.List;

import lombok.Getter;

/**
 * Estado da lista paginada do historico de acessos.
 */
@Getter
public final class AccessLogListModel {

    private final List<AccessLog> items;
    private final long totalElements;
    private final boolean hasMore;
    private final boolean loadingMore;
    /** Erro ao carregar a proxima pagina (a lista ja carregada continua na tela). */
    private final AppError loadMoreError;

    public AccessLogListModel(
            List<AccessLog> items,
            long totalElements,
            boolean hasMore,
            boolean loadingMore,
            AppError loadMoreError
    ) {
        this.items = items == null ? Collections.emptyList() : Collections.unmodifiableList(items);
        this.totalElements = totalElements;
        this.hasMore = hasMore;
        this.loadingMore = loadingMore;
        this.loadMoreError = loadMoreError;
    }
}
