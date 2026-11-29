package com.santosschein.app.data.remote.api;

import com.santosschein.app.data.remote.dto.AccessLogPageDto;
import com.santosschein.app.data.remote.dto.AccessLogSummaryDto;
import com.santosschein.app.data.remote.dto.AdminUserDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Rotas /api/v1/admin (somente perfil ADMIN). Parametros nulos nao sao enviados.
 */
public interface AdminApi {

    /**
     * @param from   data inicial (AAAA-MM-DD, fuso America/Sao_Paulo).
     * @param to     data final, inclusiva.
     * @param status EM_ABERTO, LOGOUT ou EXPIRADA.
     * @param order  "desc" para os logins mais recentes primeiro.
     */
    @GET("api/v1/admin/access-logs")
    Call<AccessLogPageDto> getAccessLogs(
            @Query("from") String from,
            @Query("to") String to,
            @Query("userId") Long userId,
            @Query("status") String status,
            @Query("order") String order,
            @Query("page") int page,
            @Query("size") int size
    );

    @GET("api/v1/admin/access-logs/summary")
    Call<AccessLogSummaryDto> getAccessSummary(@Query("from") String from, @Query("to") String to);

    @GET("api/v1/admin/users")
    Call<List<AdminUserDto>> getUsers();
}
