package com.santosschein.app.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Conta listada na area administrativa (sem dados sensiveis).
 */
@Getter
@AllArgsConstructor
public final class AdminUser {

    private final String id;
    private final String name;
    private final String email;
    private final UserRole role;

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
