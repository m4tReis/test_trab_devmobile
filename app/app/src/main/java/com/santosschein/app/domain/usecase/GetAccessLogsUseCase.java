package com.santosschein.app.domain.usecase;

import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogPage;
import com.santosschein.app.domain.repository.AdminRepository;

/**
 * RF12: consulta paginada do historico de acessos, com periodo, usuario e situacao.
 */
public final class GetAccessLogsUseCase {

    public static final int PAGE_SIZE = 20;
    static final String INVERTED_PERIOD_MESSAGE = "A data inicial deve ser anterior ou igual à data final.";

    private final AdminRepository adminRepository;

    public GetAccessLogsUseCase(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    public Result<AccessLogPage> execute(AccessLogFilter filter, int page) {
        return execute(filter, page, PAGE_SIZE);
    }

    public Result<AccessLogPage> execute(AccessLogFilter filter, int page, int size) {
        if (filter == null) {
            return ValidationUtils.validationError("Informe os filtros da consulta.");
        }
        if (filter.hasInvertedPeriod()) {
            return ValidationUtils.validationError(INVERTED_PERIOD_MESSAGE);
        }
        return adminRepository.getAccessLogs(filter, Math.max(page, 0), Math.max(size, 1));
    }
}
