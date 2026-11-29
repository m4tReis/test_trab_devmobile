package com.santosschein.app.data.repository;

import com.santosschein.app.core.error.AppError;
import com.santosschein.app.core.error.ErrorType;
import com.santosschein.app.core.network.HttpErrorMapper;
import com.santosschein.app.core.session.SessionManager;
import com.santosschein.app.core.util.Result;
import com.santosschein.app.data.remote.api.AdminApi;
import com.santosschein.app.data.remote.dto.AccessLogPageDto;
import com.santosschein.app.data.remote.dto.AccessLogSummaryDto;
import com.santosschein.app.data.remote.dto.AdminUserDto;
import com.santosschein.app.data.remote.mapper.AdminMapper;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.repository.AdminRepository;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import lombok.RequiredArgsConstructor;
import retrofit2.Response;

/**
 * Area administrativa (RF12) pela API. A permissao e sempre verificada no servidor:
 * 401 = sessao vencida ou encerrada; 403 = conta sem perfil ADMIN.
 */
@RequiredArgsConstructor
public final class RemoteAdminRepository implements AdminRepository {

    public static final String ACCESS_RESTRICTED_MESSAGE = "Acesso restrito ao administrador.";
    static final String INVALID_FILTER_MESSAGE = "Filtros inválidos. Confira o período e o usuário informados.";
    private static final String NEWEST_FIRST = "desc";

    private final AdminApi adminApi;
    private final SessionManager sessionManager;
    private final HttpErrorMapper errorMapper;
    private final AdminMapper mapper = new AdminMapper();

    @Override
    public Result<AccessLogPage> getAccessLogs(AccessLogFilter filter, int page, int size) {
        Long userId;
        try {
            userId = filter.getUserId() == null ? null : Long.valueOf(filter.getUserId());
        } catch (NumberFormatException exception) {
            return Result.failure(new AppError(ErrorType.VALIDATION, INVALID_FILTER_MESSAGE));
        }

        try {
            Response<AccessLogPageDto> response = adminApi.getAccessLogs(
                    date(filter.getFrom()),
                    date(filter.getTo()),
                    userId,
                    filter.getStatus() == null ? null : filter.getStatus().name(),
                    NEWEST_FIRST,
                    page,
                    size
            ).execute();
            if (!response.isSuccessful() || response.body() == null) {
                return error(response.code());
            }
            return Result.success(mapper.toDomain(response.body()));
        } catch (IOException exception) {
            return Result.failure(errorMapper.fromNetworkError(exception));
        } catch (RuntimeException exception) {
            return Result.failure(errorMapper.unexpected(exception));
        }
    }

    @Override
    public Result<AccessSummary> getAccessSummary(LocalDate from, LocalDate to) {
        try {
            Response<AccessLogSummaryDto> response = adminApi.getAccessSummary(date(from), date(to)).execute();
            if (!response.isSuccessful() || response.body() == null) {
                return error(response.code());
            }
            return Result.success(mapper.toDomain(response.body()));
        } catch (IOException exception) {
            return Result.failure(errorMapper.fromNetworkError(exception));
        } catch (RuntimeException exception) {
            return Result.failure(errorMapper.unexpected(exception));
        }
    }

    @Override
    public Result<List<AdminUser>> getUsers() {
        try {
            Response<List<AdminUserDto>> response = adminApi.getUsers().execute();
            if (!response.isSuccessful() || response.body() == null) {
                return error(response.code());
            }
            List<AdminUser> users = new ArrayList<>();
            for (AdminUserDto dto : response.body()) {
                users.add(mapper.toDomain(dto));
            }
            return Result.success(users);
        } catch (IOException exception) {
            return Result.failure(errorMapper.fromNetworkError(exception));
        } catch (RuntimeException exception) {
            return Result.failure(errorMapper.unexpected(exception));
        }
    }

    private <T> Result<T> error(int statusCode) {
        switch (statusCode) {
            case 401:
                sessionManager.clearSession();
                return Result.failure(errorMapper.fromHttpCode(statusCode));
            case 403:
                return Result.failure(new AppError(ErrorType.FORBIDDEN, ACCESS_RESTRICTED_MESSAGE, "403", null));
            case 400:
                return Result.failure(new AppError(ErrorType.VALIDATION, INVALID_FILTER_MESSAGE, "400", null));
            default:
                return Result.failure(errorMapper.fromHttpCode(statusCode));
        }
    }

    private static String date(LocalDate date) {
        return date == null ? null : date.toString();
    }
}
