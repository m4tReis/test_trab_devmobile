package com.santosschein.app;

import com.santosschein.app.core.error.ErrorType;
import com.santosschein.app.core.network.HttpErrorMapper;
import com.santosschein.app.core.session.SessionManager;
import com.santosschein.app.core.session.SessionStorage;
import com.santosschein.app.core.util.Result;
import com.santosschein.app.data.mock.MockAdminRepository;
import com.santosschein.app.data.mock.MockAuthRepository;
import com.santosschein.app.data.mock.MockDataStore;
import com.santosschein.app.data.mock.MockUserRepository;
import com.santosschein.app.data.remote.api.AdminApi;
import com.santosschein.app.data.remote.dto.AccessLogDto;
import com.santosschein.app.data.remote.dto.AccessLogPageDto;
import com.santosschein.app.data.remote.dto.AccessLogSummaryDto;
import com.santosschein.app.data.remote.dto.AdminUserDto;
import com.santosschein.app.data.remote.dto.UserProfileDto;
import com.santosschein.app.data.remote.mapper.AdminMapper;
import com.santosschein.app.data.repository.RemoteAdminRepository;
import com.santosschein.app.data.repository.RemoteUserRepository;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.model.AuthSession;
import com.santosschein.app.domain.model.InitialDestination;
import com.santosschein.app.domain.model.User;
import com.santosschein.app.domain.model.UserRole;
import com.santosschein.app.domain.usecase.GetAccessLogsUseCase;
import com.santosschein.app.domain.usecase.GetAccessSummaryUseCase;
import com.santosschein.app.domain.usecase.GetInitialAppDestinationUseCase;

import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Area administrativa no app (Parte 3, RF12): dominio, API remota e modo mock.
 */
public class AdminDataLayerTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    // ---- Perfil e destino inicial ----

    @Test
    public void unknownOrMissingRoleIsTreatedAsClient() {
        assertEquals(UserRole.CLIENTE, UserRole.from(null));
        assertEquals(UserRole.CLIENTE, UserRole.from("GERENTE"));
        assertEquals(UserRole.ADMIN, UserRole.from(" admin "));
    }

    @Test
    public void initialDestinationFollowsTheSavedSessionAndRole() {
        FakeSessionStorage storage = new FakeSessionStorage();
        GetInitialAppDestinationUseCase useCase = new GetInitialAppDestinationUseCase(storage);

        assertEquals(InitialDestination.LOGIN, useCase.execute());

        storage.saveJwtToken("token");
        assertEquals(InitialDestination.HOME, useCase.execute());

        storage.saveUserRole("ADMIN");
        assertEquals(InitialDestination.ADMIN, useCase.execute());

        storage.clear();
        assertEquals(InitialDestination.LOGIN, useCase.execute());
    }

    @Test
    public void noticeForTheNextScreenIsDeliveredOnlyOnce() {
        SessionManager sessionManager = new SessionManager(new FakeSessionStorage());

        sessionManager.postNotice("Você saiu da área administrativa.");

        assertEquals("Você saiu da área administrativa.", sessionManager.consumeNotice());
        assertNull(sessionManager.consumeNotice());
    }

    // ---- Casos de uso ----

    @Test
    public void invertedPeriodIsRejectedBeforeCallingTheApi() {
        RecordingAdminApi api = new RecordingAdminApi();
        GetAccessLogsUseCase useCase = new GetAccessLogsUseCase(remoteRepository(api, new FakeSessionStorage()));
        AccessLogFilter inverted = new AccessLogFilter(LocalDate.of(2026, 10, 24), LocalDate.of(2026, 10, 23), null, null, null);

        Result<AccessLogPage> result = useCase.execute(inverted, 0);

        assertFalse(result.isSuccess());
        assertEquals(ErrorType.VALIDATION, result.getError().getType());
        assertEquals(0, api.calls);
        assertFalse(new GetAccessSummaryUseCase(remoteRepository(api, new FakeSessionStorage()))
                .execute(LocalDate.of(2026, 10, 24), LocalDate.of(2026, 10, 23))
                .isSuccess());
    }

    @Test
    public void defaultFilterIsTheLastSevenDaysIncludingToday() {
        AccessLogFilter filter = AccessLogFilter.defaultFor(LocalDate.of(2026, 10, 23));

        assertEquals(LocalDate.of(2026, 10, 17), filter.getFrom());
        assertEquals(LocalDate.of(2026, 10, 23), filter.getTo());
        assertFalse(filter.hasUser());
        assertNull(filter.getStatus());
        assertEquals(filter, AccessLogFilter.lastDays(7, LocalDate.of(2026, 10, 23)));
        assertFalse(filter.equals(filter.withStatus(AccessLogStatus.LOGOUT)));
    }

    // ---- API remota ----

    @Test
    public void remoteHistorySendsFiltersAndAsksForNewestFirst() {
        RecordingAdminApi api = new RecordingAdminApi();
        api.pageResponse = Response.success(new AccessLogPageDto(
                Collections.singletonList(reportExampleA2()), 0, 20, 1, 1));
        AccessLogFilter filter = new AccessLogFilter(
                LocalDate.of(2026, 10, 23), LocalDate.of(2026, 10, 24), "7", "Ana Silva", AccessLogStatus.EM_ABERTO);

        Result<AccessLogPage> result = new GetAccessLogsUseCase(remoteRepository(api, new FakeSessionStorage()))
                .execute(filter, 2);

        assertTrue(result.isSuccess());
        assertEquals("2026-10-23", api.from);
        assertEquals("2026-10-24", api.to);
        assertEquals(Long.valueOf(7), api.userId);
        assertEquals("EM_ABERTO", api.status);
        assertEquals("desc", api.order);
        assertEquals(2, api.page);
        assertEquals(GetAccessLogsUseCase.PAGE_SIZE, api.size);
        AccessLog log = result.getData().getItems().get(0);
        assertEquals("Ana Silva", log.getUserName());
        assertEquals(AccessLogStatus.EM_ABERTO, log.getStatus());
        assertNull(log.getLogoutAt());
    }

    @Test
    public void clientWithoutAdminRoleReceivesTheRestrictedAccessMessage() {
        RecordingAdminApi api = new RecordingAdminApi();
        api.pageResponse = Response.error(403, ResponseBody.create("{}", MediaType.get("application/json")));

        Result<AccessLogPage> result = remoteRepository(api, new FakeSessionStorage())
                .getAccessLogs(AccessLogFilter.defaultFor(LocalDate.of(2026, 10, 23)), 0, 20);

        assertFalse(result.isSuccess());
        assertEquals(ErrorType.FORBIDDEN, result.getError().getType());
        assertEquals("Acesso restrito ao administrador.", result.getError().getMessage());
    }

    @Test
    public void expiredAdminSessionClearsTheLocalSession() {
        FakeSessionStorage storage = new FakeSessionStorage();
        storage.saveJwtToken("token-admin");
        storage.saveUserRole("ADMIN");
        RecordingAdminApi api = new RecordingAdminApi();
        api.summaryResponse = Response.error(401, ResponseBody.create("{}", MediaType.get("application/json")));

        Result<AccessSummary> result = remoteRepository(api, storage).getAccessSummary(null, null);

        assertEquals(ErrorType.UNAUTHORIZED, result.getError().getType());
        assertFalse(storage.hasActiveSession());
        assertNull(storage.getUserRole());
    }

    @Test
    public void remoteSummaryAndUsersAreMapped() {
        RecordingAdminApi api = new RecordingAdminApi();
        api.summaryResponse = Response.success(new AccessLogSummaryDto(6, 2, 3, 1, 4));
        api.usersResponse = Response.success(Arrays.asList(
                new AdminUserDto(1L, "Admin Complexo", "admin@exemplo.com", "ADMIN"),
                new AdminUserDto(7L, "Ana Silva", "ana@exemplo.com", "CLIENTE")
        ));
        RemoteAdminRepository repository = remoteRepository(api, new FakeSessionStorage());

        AccessSummary summary = repository.getAccessSummary(LocalDate.of(2026, 10, 17), LocalDate.of(2026, 10, 23)).getData();
        List<AdminUser> users = repository.getUsers().getData();

        assertEquals(6, summary.getTotal());
        assertEquals(2, summary.countOf(AccessLogStatus.EM_ABERTO));
        assertEquals(3, summary.countOf(AccessLogStatus.LOGOUT));
        assertEquals(1, summary.countOf(AccessLogStatus.EXPIRADA));
        assertEquals(4, summary.getActiveUsers());
        assertEquals("2026-10-17", api.from);
        assertTrue(users.get(0).isAdmin());
        assertEquals("7", users.get(1).getId());
        assertFalse(users.get(1).isAdmin());
    }

    @Test
    public void networkFailureIsReportedAsConnectionError() {
        RecordingAdminApi api = new RecordingAdminApi();
        api.offline = true;

        Result<List<AdminUser>> result = remoteRepository(api, new FakeSessionStorage()).getUsers();

        assertEquals(ErrorType.NETWORK, result.getError().getType());
    }

    @Test
    public void mapperKeepsLogoutEmptyWhenTheSessionExpired() {
        AccessLogDto expired = new AccessLogDto(9L, "Bruno Souza", " ", "2026-10-23T21:00:00Z", null,
                "2026-10-23T22:00:00Z", "2026-10-23T22:00:00Z", "EXPIRADA");

        AccessLog log = new AdminMapper().toDomain(expired);

        assertEquals("9", log.getUserId());
        assertNull(log.getDevice());
        assertNull(log.getLogoutAt());
        assertEquals(Instant.parse("2026-10-23T22:00:00Z"), log.getClosedAt());
        assertEquals(AccessLogStatus.EXPIRADA, log.getStatus());
    }

    @Test
    public void profileFromTheServerDecidesTheAreaOpenedNextTime() throws Exception {
        FakeSessionStorage storage = new FakeSessionStorage();
        storage.saveJwtToken("token-admin");
        UserProfileDto dto = new UserProfileDto();
        setField(dto, "id", "1");
        setField(dto, "firstName", "Admin");
        setField(dto, "lastName", "Complexo");
        setField(dto, "birthDate", "1990-01-15");
        setField(dto, "document", "10000000001");
        setField(dto, "email", "admin@exemplo.com");
        setField(dto, "role", "ADMIN");
        RemoteUserRepository repository = new RemoteUserRepository(
                () -> new ImmediateCall<>(Response.success(dto)),
                new SessionManager(storage),
                new HttpErrorMapper()
        );

        Result<User> result = repository.getProfile();

        assertTrue(result.getData().isAdmin());
        assertEquals("ADMIN", storage.getUserRole());
        assertEquals(InitialDestination.ADMIN, new GetInitialAppDestinationUseCase(storage).execute());
    }

    // ---- Modo mock ----

    @Test
    public void mockAdminLoginOpensAnAdminSessionThatAppearsInTheHistory() {
        FakeSessionStorage storage = new FakeSessionStorage();
        MockDataStore dataStore = new MockDataStore();
        MockAuthRepository auth = new MockAuthRepository(dataStore, new SessionManager(storage));
        MockAdminRepository admin = new MockAdminRepository(dataStore);
        LocalDate today = LocalDate.now(SAO_PAULO);

        Result<AuthSession> login = auth.login("ADMIN@teste.com", MockDataStore.ADMIN_PASSWORD);

        assertTrue(login.isSuccess());
        assertTrue(login.getData().getUser().isAdmin());
        assertEquals("ADMIN", storage.getUserRole());
        assertTrue(new MockUserRepository(dataStore).getProfile().getData().isAdmin());
        AccessLog newest = admin.getAccessLogs(AccessLogFilter.defaultFor(today), 0, 20).getData().getItems().get(0);
        assertEquals("Admin Complexo", newest.getUserName());
        assertEquals(MockDataStore.CURRENT_DEVICE, newest.getDevice());
        assertEquals(AccessLogStatus.EM_ABERTO, newest.getStatus());

        auth.logout();

        AccessLog afterLogout = admin.getAccessLogs(AccessLogFilter.defaultFor(today), 0, 20).getData().getItems().get(0);
        assertEquals(AccessLogStatus.LOGOUT, afterLogout.getStatus());
        assertEquals(afterLogout.getLogoutAt(), afterLogout.getClosedAt());
        assertFalse(storage.hasActiveSession());
    }

    @Test
    public void mockHistoryAppliesFiltersNewestFirstAndPagination() {
        MockAdminRepository admin = new MockAdminRepository(new MockDataStore());
        LocalDate today = LocalDate.now(SAO_PAULO);
        AccessLogFilter lastThirtyDays = AccessLogFilter.lastDays(30, today);

        AccessLogPage firstPage = admin.getAccessLogs(lastThirtyDays, 0, 5).getData();
        AccessLogPage secondPage = admin.getAccessLogs(lastThirtyDays, 1, 5).getData();
        AccessLogPage open = admin.getAccessLogs(lastThirtyDays.withStatus(AccessLogStatus.EM_ABERTO), 0, 20).getData();
        AccessLogPage ana = admin.getAccessLogs(lastThirtyDays.withUser("user_ana", "Ana Silva"), 0, 20).getData();

        assertEquals(12, firstPage.getTotalElements());
        assertEquals(3, firstPage.getTotalPages());
        assertTrue(firstPage.hasNext());
        assertEquals(5, secondPage.getItems().size());
        List<AccessLog> items = firstPage.getItems();
        for (int i = 1; i < items.size(); i++) {
            assertFalse(items.get(i).getLoginAt().isAfter(items.get(i - 1).getLoginAt()));
        }
        assertFalse(secondPage.getItems().get(0).getLoginAt().isAfter(items.get(items.size() - 1).getLoginAt()));
        assertEquals(1, open.getTotalElements());
        assertEquals("Android B", open.getItems().get(0).getDevice());
        assertEquals(3, ana.getTotalElements());
    }

    @Test
    public void mockSummaryMatchesTheHistory() {
        MockDataStore dataStore = new MockDataStore();
        MockAdminRepository admin = new MockAdminRepository(dataStore);
        LocalDate today = LocalDate.now(SAO_PAULO);

        AccessSummary summary = admin.getAccessSummary(today.minusDays(29), today).getData();

        assertEquals(12, summary.getTotal());
        assertEquals(summary.getTotal(), summary.getOpen() + summary.getLoggedOut() + summary.getExpired());
        assertEquals(1, summary.getOpen());
        assertEquals(6, summary.getActiveUsers());
        List<AdminUser> users = admin.getUsers().getData();
        assertEquals(dataStore.getUsers().size(), users.size());
        assertEquals("Admin Complexo", users.get(0).getName());
        assertTrue(users.get(0).isAdmin());
    }

    // ---- Apoio ----

    private static AccessLogDto reportExampleA2() {
        return new AccessLogDto(7L, "Ana Silva", "Android B", "2026-10-23T22:10:00Z", null,
                "2026-10-23T23:10:00Z", null, "EM_ABERTO");
    }

    private static RemoteAdminRepository remoteRepository(AdminApi api, SessionStorage storage) {
        return new RemoteAdminRepository(api, new SessionManager(storage), new HttpErrorMapper());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    static final class FakeSessionStorage implements SessionStorage {

        private String token;
        private String role;

        @Override
        public void saveJwtToken(String token) {
            this.token = token;
        }

        @Override
        public String getJwtToken() {
            return token;
        }

        @Override
        public void saveUserRole(String role) {
            this.role = role;
        }

        @Override
        public String getUserRole() {
            return role;
        }

        @Override
        public void clear() {
            token = null;
            role = null;
        }

        @Override
        public boolean hasActiveSession() {
            return token != null && !token.trim().isEmpty();
        }
    }

    private static final class RecordingAdminApi implements AdminApi {

        Response<AccessLogPageDto> pageResponse = Response.success(new AccessLogPageDto(Collections.emptyList(), 0, 20, 0, 0));
        Response<AccessLogSummaryDto> summaryResponse = Response.success(new AccessLogSummaryDto());
        Response<List<AdminUserDto>> usersResponse = Response.success(Collections.emptyList());
        boolean offline;
        int calls;
        String from;
        String to;
        Long userId;
        String status;
        String order;
        int page;
        int size;

        @Override
        public Call<AccessLogPageDto> getAccessLogs(
                String from, String to, Long userId, String status, String order, int page, int size) {
            calls++;
            this.from = from;
            this.to = to;
            this.userId = userId;
            this.status = status;
            this.order = order;
            this.page = page;
            this.size = size;
            return call(pageResponse);
        }

        @Override
        public Call<AccessLogSummaryDto> getAccessSummary(String from, String to) {
            calls++;
            this.from = from;
            this.to = to;
            return call(summaryResponse);
        }

        @Override
        public Call<List<AdminUserDto>> getUsers() {
            calls++;
            return call(usersResponse);
        }

        private <T> Call<T> call(Response<T> response) {
            return offline ? new ImmediateCall<>(null) : new ImmediateCall<>(response);
        }
    }

    /**
     * Chamada Retrofit sincrona para os testes; sem resposta, simula falta de conexao.
     */
    static final class ImmediateCall<T> implements Call<T> {

        private final Response<T> response;

        ImmediateCall(Response<T> response) {
            this.response = response;
        }

        @Override
        public Response<T> execute() throws IOException {
            if (response == null) {
                throw new IOException("offline");
            }
            return response;
        }

        @Override
        public void enqueue(Callback<T> callback) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isExecuted() {
            return true;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            return new ImmediateCall<>(response);
        }

        @Override
        public Request request() {
            return new Request.Builder().url("http://localhost/").build();
        }

        @Override
        public Timeout timeout() {
            return Timeout.NONE;
        }
    }
}
