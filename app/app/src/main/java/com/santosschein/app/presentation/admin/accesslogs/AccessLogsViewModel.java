package com.santosschein.app.presentation.admin.accesslogs;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.santosschein.app.core.error.AppError;
import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.usecase.GetAccessLogsUseCase;
import com.santosschein.app.domain.usecase.GetAdminUsersUseCase;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.common.UiState;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * RF12 no app: historico de acessos com filtros de periodo, usuario e situacao, mais recentes
 * primeiro e carregamento por paginas conforme a lista e rolada.
 */
public final class AccessLogsViewModel extends ViewModel {

    public static final String EMPTY_MESSAGE = "Nenhum acesso encontrado para os filtros informados";

    private final GetAccessLogsUseCase getAccessLogsUseCase;
    private final GetAdminUsersUseCase getAdminUsersUseCase;
    private final Clock clock;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final MutableLiveData<AccessLogFilter> filter;
    private final MutableLiveData<UiState<AccessLogListModel>> state = new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<UiState<List<AdminUser>>> users = new MutableLiveData<>(UiState.idle());

    // Estado da paginacao, protegido por "this" (alterado na thread de fundo).
    private final List<AccessLog> items = new ArrayList<>();
    private long totalElements;
    private int loadedPages;
    private boolean hasMore;
    private boolean loadingMore;
    private int generation;

    public AccessLogsViewModel(GetAccessLogsUseCase getAccessLogsUseCase, GetAdminUsersUseCase getAdminUsersUseCase) {
        this(getAccessLogsUseCase, getAdminUsersUseCase, Clock.system(AdminFormatters.DISPLAY_ZONE));
    }

    public AccessLogsViewModel(
            GetAccessLogsUseCase getAccessLogsUseCase,
            GetAdminUsersUseCase getAdminUsersUseCase,
            Clock clock
    ) {
        this.getAccessLogsUseCase = getAccessLogsUseCase;
        this.getAdminUsersUseCase = getAdminUsersUseCase;
        this.clock = clock;
        this.filter = new MutableLiveData<>(AccessLogFilter.defaultFor(LocalDate.now(clock)));
    }

    public LiveData<AccessLogFilter> getFilter() {
        return filter;
    }

    public LiveData<UiState<AccessLogListModel>> getState() {
        return state;
    }

    public LiveData<UiState<List<AdminUser>>> getUsers() {
        return users;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    /**
     * Primeira abertura da tela: carrega com o filtro atual se nada foi carregado ainda.
     */
    public void start() {
        UiState<AccessLogListModel> current = state.getValue();
        if (current == null || current.getStatus() == UiState.Status.IDLE) {
            reload(false);
        }
    }

    public void applyFilter(AccessLogFilter newFilter) {
        if (newFilter == null) {
            return;
        }
        filter.setValue(newFilter);
        reload(false);
    }

    public void selectPeriod(LocalDate from, LocalDate to) {
        applyFilter(currentFilter().withPeriod(from, to));
    }

    public void selectUser(AdminUser user) {
        applyFilter(user == null
                ? currentFilter().withUser(null, null)
                : currentFilter().withUser(user.getId(), user.getName()));
    }

    public void selectStatus(AccessLogStatus status) {
        if (status != currentFilter().getStatus()) {
            applyFilter(currentFilter().withStatus(status));
        }
    }

    public void clearFilters() {
        applyFilter(AccessLogFilter.defaultFor(today()));
    }

    public boolean hasCustomFilter() {
        return !AccessLogFilter.defaultFor(today()).equals(currentFilter());
    }

    /**
     * Puxar para atualizar: recarrega a primeira pagina mantendo a lista na tela.
     */
    public void refresh() {
        reload(true);
    }

    public void retry() {
        reload(false);
    }

    /**
     * Proxima pagina, pedida quando a rolagem chega perto do fim da lista.
     */
    public void loadMore() {
        AccessLogFilter requested = currentFilter();
        int requestGeneration;
        int nextPage;
        synchronized (this) {
            UiState<AccessLogListModel> current = state.getValue();
            if (loadingMore || !hasMore || current == null || !current.isSuccess()) {
                return;
            }
            loadingMore = true;
            requestGeneration = generation;
            nextPage = loadedPages;
            publish(null);
        }

        executorService.execute(() -> {
            Result<AccessLogPage> result = getAccessLogsUseCase.execute(requested, nextPage);
            synchronized (this) {
                if (requestGeneration != generation) {
                    return;
                }
                loadingMore = false;
                if (!result.isSuccess()) {
                    publish(result.getError());
                    return;
                }
                AccessLogPage page = result.getData();
                items.addAll(page.getItems());
                loadedPages++;
                totalElements = page.getTotalElements();
                hasMore = page.hasNext() && !page.getItems().isEmpty();
                publish(null);
            }
        });
    }

    /**
     * Contas para o filtro de usuario (carregadas uma vez).
     */
    public void loadUsers() {
        UiState<List<AdminUser>> current = users.getValue();
        if (current != null && (current.isSuccess() || current.isLoading())) {
            return;
        }
        users.setValue(UiState.loading());
        executorService.execute(() -> {
            Result<List<AdminUser>> result = getAdminUsersUseCase.execute();
            users.postValue(result.isSuccess()
                    ? UiState.success(result.getData())
                    : UiState.error(result.getError()));
        });
    }

    private AccessLogFilter currentFilter() {
        AccessLogFilter current = filter.getValue();
        return current != null ? current : AccessLogFilter.defaultFor(today());
    }

    private void reload(boolean keepContent) {
        AccessLogFilter requested = currentFilter();
        int requestGeneration;
        synchronized (this) {
            requestGeneration = ++generation;
            loadingMore = false;
        }
        UiState<AccessLogListModel> current = state.getValue();
        if (!keepContent || current == null || current.isLoading() || current.isError()
                || current.getStatus() == UiState.Status.IDLE) {
            state.setValue(UiState.loading());
        }

        executorService.execute(() -> {
            Result<AccessLogPage> result = getAccessLogsUseCase.execute(requested, 0);
            synchronized (this) {
                if (requestGeneration != generation) {
                    return;
                }
                if (!result.isSuccess()) {
                    items.clear();
                    hasMore = false;
                    state.postValue(UiState.error(result.getError()));
                    return;
                }
                AccessLogPage page = result.getData();
                items.clear();
                items.addAll(page.getItems());
                loadedPages = 1;
                totalElements = page.getTotalElements();
                hasMore = page.hasNext() && !page.getItems().isEmpty();
                publish(null);
            }
        });
    }

    /**
     * Publica uma copia do estado atual (chamar com o lock de "this").
     */
    private void publish(AppError loadMoreError) {
        AccessLogListModel model = new AccessLogListModel(
                new ArrayList<>(items),
                totalElements,
                hasMore,
                loadingMore,
                loadMoreError
        );
        state.postValue(items.isEmpty() ? UiState.empty(EMPTY_MESSAGE, model) : UiState.success(model));
    }

    @Override
    protected void onCleared() {
        executorService.shutdownNow();
    }
}
