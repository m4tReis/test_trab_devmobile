package com.santosschein.app.domain.usecase;

import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.repository.AdminRepository;

import java.util.List;

/**
 * Contas cadastradas (filtro de usuario do historico e lista de usuarios da area administrativa).
 */
public final class GetAdminUsersUseCase {

    private final AdminRepository adminRepository;

    public GetAdminUsersUseCase(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    public Result<List<AdminUser>> execute() {
        return adminRepository.getUsers();
    }
}
