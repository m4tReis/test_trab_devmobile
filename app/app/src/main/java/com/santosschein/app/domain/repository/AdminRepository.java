package com.santosschein.app.domain.repository;

import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.model.AdminUser;

import java.time.LocalDate;
import java.util.List;

/**
 * Consultas somente leitura da area administrativa (RF12). A API responde 401 sem sessao valida
 * e 403 para contas sem perfil ADMIN.
 */
public interface AdminRepository {

    /**
     * Historico de acessos com os filtros informados, mais recentes primeiro.
     */
    Result<AccessLogPage> getAccessLogs(AccessLogFilter filter, int page, int size);

    /**
     * Totais por situacao no periodo (datas locais, inclusivas; nulas = sem limite).
     */
    Result<AccessSummary> getAccessSummary(LocalDate from, LocalDate to);

    /**
     * Contas cadastradas, ordenadas pelo nome.
     */
    Result<List<AdminUser>> getUsers();
}
