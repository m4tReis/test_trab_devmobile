package com.santosschein.app.domain.usecase;

import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.repository.AdminRepository;

import java.time.LocalDate;

/**
 * Totais do painel do administrador: acessos no periodo por situacao e usuarios diferentes.
 */
public final class GetAccessSummaryUseCase {

    private final AdminRepository adminRepository;

    public GetAccessSummaryUseCase(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    public Result<AccessSummary> execute(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            return ValidationUtils.validationError(GetAccessLogsUseCase.INVERTED_PERIOD_MESSAGE);
        }
        return adminRepository.getAccessSummary(from, to);
    }
}
