package com.santosschein.app.presentation.admin.dashboard;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.usecase.GetAccessLogsUseCase;
import com.santosschein.app.domain.usecase.GetAccessSummaryUseCase;
import com.santosschein.app.domain.usecase.GetAdminUsersUseCase;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.common.UiState;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Painel do administrador: totais por situacao no periodo, acessos recentes e contas cadastradas.
 */
public final class AdminDashboardViewModel extends ViewModel {

    static final int RECENT_LIMIT = 5;

    private final GetAccessSummaryUseCase getAccessSummaryUseCase;
    private final GetAccessLogsUseCase getAccessLogsUseCase;
    private final GetAdminUsersUseCase getAdminUsersUseCase;
    private final Clock clock;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final AtomicInteger latestRequest = new AtomicInteger();
    private final MutableLiveData<UiState<DashboardModel>> state = new MutableLiveData<>(UiState.idle());
    private DashboardPeriod period = DashboardPeriod.LAST_7_DAYS;

    public AdminDashboardViewModel(
            GetAccessSummaryUseCase getAccessSummaryUseCase,
            GetAccessLogsUseCase getAccessLogsUseCase,
            GetAdminUsersUseCase getAdminUsersUseCase
    ) {
        this(getAccessSummaryUseCase, getAccessLogsUseCase, getAdminUsersUseCase,
                Clock.system(AdminFormatters.DISPLAY_ZONE));
    }

    public AdminDashboardViewModel(
            GetAccessSummaryUseCase getAccessSummaryUseCase,
            GetAccessLogsUseCase getAccessLogsUseCase,
            GetAdminUsersUseCase getAdminUsersUseCase,
            Clock clock
    ) {
        this.getAccessSummaryUseCase = getAccessSummaryUseCase;
        this.getAccessLogsUseCase = getAccessLogsUseCase;
        this.getAdminUsersUseCase = getAdminUsersUseCase;
        this.clock = clock;
    }

    public LiveData<UiState<DashboardModel>> getState() {
        return state;
    }

    public DashboardPeriod getPeriod() {
        return period;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public void selectPeriod(DashboardPeriod newPeriod) {
        if (newPeriod != null && newPeriod != period) {
            period = newPeriod;
            load();
        }
    }

    /**
     * Carrega o painel; com dados na tela (atualizacao), mantem o conteudo ate a resposta chegar.
     */
    public void load() {
        DashboardPeriod requestedPeriod = period;
        LocalDate to = today();
        LocalDate from = requestedPeriod.startFrom(to);
        int request = latestRequest.incrementAndGet();
        UiState<DashboardModel> current = state.getValue();
        if (current == null || !current.isSuccess()) {
            state.setValue(UiState.loading());
        }

        executorService.execute(() -> {
            Result<AccessSummary> summary = getAccessSummaryUseCase.execute(from, to);
            if (!summary.isSuccess()) {
                post(request, UiState.error(summary.getError()));
                return;
            }
            Result<AccessLogPage> recent = getAccessLogsUseCase.execute(
                    new AccessLogFilter(from, to, null, null, null),
                    0,
                    RECENT_LIMIT
            );
            if (!recent.isSuccess()) {
                post(request, UiState.error(recent.getError()));
                return;
            }
            Result<List<AdminUser>> users = getAdminUsersUseCase.execute();
            if (!users.isSuccess()) {
                post(request, UiState.error(users.getError()));
                return;
            }

            int administrators = 0;
            for (AdminUser user : users.getData()) {
                if (user.isAdmin()) {
                    administrators++;
                }
            }
            post(request, UiState.success(new DashboardModel(
                    requestedPeriod,
                    from,
                    to,
                    summary.getData(),
                    recent.getData().getItems(),
                    users.getData().size(),
                    administrators
            )));
        });
    }

    /**
     * Ignora respostas de um periodo que ja foi trocado.
     */
    private void post(int request, UiState<DashboardModel> newState) {
        if (request == latestRequest.get()) {
            state.postValue(newState);
        }
    }

    @Override
    protected void onCleared() {
        executorService.shutdownNow();
    }
}
