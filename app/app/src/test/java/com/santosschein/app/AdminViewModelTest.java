package com.santosschein.app;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.santosschein.app.core.error.AppError;
import com.santosschein.app.core.error.ErrorType;
import com.santosschein.app.core.session.SessionManager;
import com.santosschein.app.core.util.Result;
import com.santosschein.app.data.mock.MockAdminRepository;
import com.santosschein.app.data.mock.MockAuthRepository;
import com.santosschein.app.data.mock.MockDataStore;
import com.santosschein.app.data.mock.MockUserRepository;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.model.AuthSession;
import com.santosschein.app.domain.model.RegisterUserInput;
import com.santosschein.app.domain.model.User;
import com.santosschein.app.domain.model.UserRole;
import com.santosschein.app.domain.repository.AdminRepository;
import com.santosschein.app.domain.repository.AuthRepository;
import com.santosschein.app.domain.usecase.GetAccessLogsUseCase;
import com.santosschein.app.domain.usecase.GetAccessSummaryUseCase;
import com.santosschein.app.domain.usecase.GetAdminUsersUseCase;
import com.santosschein.app.domain.usecase.GetProfileUseCase;
import com.santosschein.app.domain.usecase.LoginUseCase;
import com.santosschein.app.presentation.admin.accesslogs.AccessLogListModel;
import com.santosschein.app.presentation.admin.accesslogs.AccessLogsViewModel;
import com.santosschein.app.presentation.admin.dashboard.AdminDashboardViewModel;
import com.santosschein.app.presentation.admin.dashboard.DashboardModel;
import com.santosschein.app.presentation.admin.dashboard.DashboardPeriod;
import com.santosschein.app.presentation.admin.users.AdminUsersViewModel;
import com.santosschein.app.presentation.auth.login.LoginViewModel;
import com.santosschein.app.presentation.common.UiState;

import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Estados das telas da area administrativa no app.
 */
public class AdminViewModelTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    /** 23/10/2026 19:40 em Sao Paulo. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-23T22:40:00Z"), SAO_PAULO);

    @Rule
    public final InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    @Test
    public void adminLoginInMockModeFinishesWithTheAdminProfile() throws InterruptedException {
        MockDataStore dataStore = new MockDataStore();
        SessionManager sessionManager = new SessionManager(new AdminDataLayerTest.FakeSessionStorage());
        LoginViewModel viewModel = new LoginViewModel(
                new LoginUseCase(new MockAuthRepository(dataStore, sessionManager)),
                new GetProfileUseCase(new MockUserRepository(dataStore))
        );

        UiState<AuthSession> state = awaitState(viewModel.getLoginState(),
                () -> viewModel.login(MockDataStore.ADMIN_EMAIL, MockDataStore.ADMIN_PASSWORD),
                UiState::isSuccess);

        assertTrue(state.getData().getUser().isAdmin());
        assertTrue(sessionManager.isAdminSession());
    }

    @Test
    public void loginWithoutUserInTheResponseLooksUpTheProfileToChooseTheArea() throws InterruptedException {
        User admin = new User("1", "Admin", "Complexo", LocalDate.of(1990, 1, 15), "10000000001",
                "admin@exemplo.com", UserRole.ADMIN);
        LoginViewModel viewModel = new LoginViewModel(
                new LoginUseCase(new TokenOnlyAuthRepository()),
                new GetProfileUseCase(() -> Result.success(admin))
        );

        UiState<AuthSession> state = awaitState(viewModel.getLoginState(),
                () -> viewModel.login("admin@exemplo.com", "Senha@123"),
                UiState::isSuccess);

        assertEquals("token-api", state.getData().getJwtToken());
        assertTrue(state.getData().getUser().isAdmin());
    }

    @Test
    public void loginStillSucceedsWhenTheProfileCannotBeLoaded() throws InterruptedException {
        LoginViewModel viewModel = new LoginViewModel(
                new LoginUseCase(new TokenOnlyAuthRepository()),
                new GetProfileUseCase(() -> Result.failure(new AppError(ErrorType.NETWORK, "sem rede")))
        );

        UiState<AuthSession> state = awaitState(viewModel.getLoginState(),
                () -> viewModel.login("ana@exemplo.com", "Senha@123"),
                UiState::isSuccess);

        assertEquals(null, state.getData().getUser());
    }

    @Test
    public void historyLoadsNewestFirstAndAppendsTheNextPage() throws InterruptedException {
        PagedAdminRepository repository = new PagedAdminRepository(45);
        AccessLogsViewModel viewModel = accessLogsViewModel(repository);

        UiState<AccessLogListModel> first = awaitState(viewModel.getState(), viewModel::start, UiState::isSuccess);
        assertEquals(20, first.getData().getItems().size());
        assertEquals(45, first.getData().getTotalElements());
        assertTrue(first.getData().isHasMore());
        assertEquals(AccessLogFilter.defaultFor(LocalDate.of(2026, 10, 23)), repository.lastFilter);

        UiState<AccessLogListModel> second = awaitState(viewModel.getState(), viewModel::loadMore,
                state -> state.isSuccess() && state.getData().getItems().size() == 40);
        assertTrue(second.getData().isHasMore());

        UiState<AccessLogListModel> third = awaitState(viewModel.getState(), viewModel::loadMore,
                state -> state.isSuccess() && state.getData().getItems().size() == 45);
        assertFalse(third.getData().isHasMore());
        assertEquals(Arrays.asList(0, 1, 2), repository.requestedPages);
    }

    @Test
    public void historyWithoutResultsShowsTheReportMessage() throws InterruptedException {
        AccessLogsViewModel viewModel = accessLogsViewModel(new PagedAdminRepository(0));

        UiState<AccessLogListModel> state = awaitState(viewModel.getState(), viewModel::start, UiState::isEmpty);

        assertEquals("Nenhum acesso encontrado para os filtros informados", state.getMessage());
    }

    @Test
    public void changingFiltersReloadsFromTheFirstPage() throws InterruptedException {
        PagedAdminRepository repository = new PagedAdminRepository(45);
        AccessLogsViewModel viewModel = accessLogsViewModel(repository);
        awaitState(viewModel.getState(), viewModel::start, UiState::isSuccess);

        awaitState(viewModel.getState(), () -> viewModel.selectStatus(AccessLogStatus.EXPIRADA), UiState::isSuccess);
        AdminUser ana = new AdminUser("7", "Ana Silva", "ana@exemplo.com", UserRole.CLIENTE);
        awaitState(viewModel.getState(), () -> viewModel.selectUser(ana), UiState::isSuccess);

        assertEquals(AccessLogStatus.EXPIRADA, repository.lastFilter.getStatus());
        assertEquals("7", repository.lastFilter.getUserId());
        assertEquals("Ana Silva", viewModel.getFilter().getValue().getUserName());
        assertTrue(viewModel.hasCustomFilter());
        assertEquals(Arrays.asList(0, 0, 0), repository.requestedPages);

        awaitState(viewModel.getState(), viewModel::clearFilters, UiState::isSuccess);
        assertFalse(viewModel.hasCustomFilter());
    }

    @Test
    public void historyReportsPermissionErrorsToTheScreen() throws InterruptedException {
        PagedAdminRepository repository = new PagedAdminRepository(3);
        repository.error = new AppError(ErrorType.FORBIDDEN, "Acesso restrito ao administrador.");
        AccessLogsViewModel viewModel = accessLogsViewModel(repository);

        UiState<AccessLogListModel> state = awaitState(viewModel.getState(), viewModel::start, UiState::isError);

        assertEquals(ErrorType.FORBIDDEN, state.getError().getType());
        assertEquals("Acesso restrito ao administrador.", state.getErrorMessage());
    }

    @Test
    public void dashboardShowsTotalsRecentAccessesAndAccounts() throws InterruptedException {
        PagedAdminRepository repository = new PagedAdminRepository(45);
        AdminDashboardViewModel viewModel = new AdminDashboardViewModel(
                new GetAccessSummaryUseCase(repository),
                new GetAccessLogsUseCase(repository),
                new GetAdminUsersUseCase(repository),
                CLOCK
        );

        UiState<DashboardModel> state = awaitState(viewModel.getState(), viewModel::load, UiState::isSuccess);

        DashboardModel model = state.getData();
        assertEquals(DashboardPeriod.LAST_7_DAYS, model.getPeriod());
        assertEquals(LocalDate.of(2026, 10, 17), model.getFrom());
        assertEquals(LocalDate.of(2026, 10, 23), model.getTo());
        assertEquals(45, model.getSummary().getTotal());
        assertEquals(5, model.getRecentAccesses().size());
        assertEquals(3, model.getRegisteredUsers());
        assertEquals(1, model.getAdministrators());

        UiState<DashboardModel> today = awaitState(viewModel.getState(),
                () -> viewModel.selectPeriod(DashboardPeriod.TODAY),
                s -> s.isSuccess() && s.getData().getPeriod() == DashboardPeriod.TODAY);
        assertEquals(LocalDate.of(2026, 10, 23), today.getData().getFrom());
    }

    @Test
    public void dashboardWithMockDataAddsUpTheSessions() throws InterruptedException {
        MockAdminRepository repository = new MockAdminRepository(new MockDataStore());
        AdminDashboardViewModel viewModel = new AdminDashboardViewModel(
                new GetAccessSummaryUseCase(repository),
                new GetAccessLogsUseCase(repository),
                new GetAdminUsersUseCase(repository)
        );

        UiState<DashboardModel> state = awaitState(viewModel.getState(),
                () -> viewModel.selectPeriod(DashboardPeriod.LAST_30_DAYS), UiState::isSuccess);

        AccessSummary summary = state.getData().getSummary();
        assertEquals(12, summary.getTotal());
        assertEquals(summary.getTotal(), summary.getOpen() + summary.getLoggedOut() + summary.getExpired());
        assertEquals(6, state.getData().getRegisteredUsers());
        assertEquals(1, state.getData().getAdministrators());
    }

    @Test
    public void usersCanBeSearchedWithoutAccentsAndFilteredByRole() throws InterruptedException {
        AdminUsersViewModel viewModel = new AdminUsersViewModel(new GetAdminUsersUseCase(new PagedAdminRepository(0)));
        UiState<List<AdminUser>> state = awaitState(viewModel.getState(), viewModel::start, UiState::isSuccess);
        viewModel.onUsersLoaded(state.getData());

        viewModel.setQuery("joao");
        assertEquals(1, viewModel.getVisibleUsers().getValue().size());
        assertEquals("João Pereira", viewModel.getVisibleUsers().getValue().get(0).getName());

        viewModel.setQuery("");
        viewModel.setRoleFilter(UserRole.ADMIN);
        assertEquals(1, viewModel.getVisibleUsers().getValue().size());
        assertTrue(viewModel.getVisibleUsers().getValue().get(0).isAdmin());

        viewModel.setRoleFilter(null);
        assertEquals(3, viewModel.getVisibleUsers().getValue().size());
    }

    // ---- Apoio ----

    private static AccessLogsViewModel accessLogsViewModel(AdminRepository repository) {
        return new AccessLogsViewModel(
                new GetAccessLogsUseCase(repository),
                new GetAdminUsersUseCase(repository),
                CLOCK
        );
    }

    /**
     * Executa a acao e espera o primeiro estado que atende a condicao.
     */
    private static <T> UiState<T> awaitState(
            LiveData<UiState<T>> liveData,
            Runnable action,
            Predicate<UiState<T>> condition
    ) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        List<UiState<T>> matched = new ArrayList<>();
        boolean[] started = {false};
        Observer<UiState<T>> observer = state -> {
            if (started[0] && state != null && matched.isEmpty() && condition.test(state)) {
                matched.add(state);
                latch.countDown();
            }
        };
        liveData.observeForever(observer);
        try {
            started[0] = true;
            action.run();
            assertTrue("estado esperado nao chegou", latch.await(3, TimeUnit.SECONDS));
            assertNotNull(matched.get(0));
            return matched.get(0);
        } finally {
            liveData.removeObserver(observer);
        }
    }

    /**
     * API administrativa falsa com {@code total} acessos, paginados como no servidor.
     */
    private static final class PagedAdminRepository implements AdminRepository {

        private final int total;
        final List<Integer> requestedPages = Collections.synchronizedList(new ArrayList<>());
        volatile AccessLogFilter lastFilter;
        volatile AppError error;

        PagedAdminRepository(int total) {
            this.total = total;
        }

        @Override
        public Result<AccessLogPage> getAccessLogs(AccessLogFilter filter, int page, int size) {
            if (error != null) {
                return Result.failure(error);
            }
            lastFilter = filter;
            requestedPages.add(page);
            List<AccessLog> items = new ArrayList<>();
            Instant newest = Instant.parse("2026-10-23T22:00:00Z");
            for (int index = page * size; index < Math.min((page + 1) * size, total); index++) {
                Instant loginAt = newest.minusSeconds(600L * index);
                items.add(new AccessLog("7", "Ana Silva", "Android A", loginAt, null,
                        loginAt.plusSeconds(3600), null, AccessLogStatus.EM_ABERTO));
            }
            int totalPages = (total + size - 1) / size;
            return Result.success(new AccessLogPage(items, page, total, totalPages));
        }

        @Override
        public Result<AccessSummary> getAccessSummary(LocalDate from, LocalDate to) {
            if (error != null) {
                return Result.failure(error);
            }
            return Result.success(new AccessSummary(total, total, 0, 0, 1));
        }

        @Override
        public Result<List<AdminUser>> getUsers() {
            if (error != null) {
                return Result.failure(error);
            }
            return Result.success(Arrays.asList(
                    new AdminUser("1", "Admin Complexo", "admin@exemplo.com", UserRole.ADMIN),
                    new AdminUser("7", "Ana Silva", "ana@exemplo.com", UserRole.CLIENTE),
                    new AdminUser("8", "João Pereira", "joao@exemplo.com", UserRole.CLIENTE)
            ));
        }
    }

    /**
     * Login como na API: devolve so o token, sem os dados do usuario.
     */
    private static final class TokenOnlyAuthRepository implements AuthRepository {

        @Override
        public Result<AuthSession> login(String email, String password) {
            return Result.success(new AuthSession("token-api", null));
        }

        @Override
        public Result<Void> register(RegisterUserInput input) {
            return Result.success(null);
        }

        @Override
        public Result<Void> logout() {
            return Result.success(null);
        }
    }
}
