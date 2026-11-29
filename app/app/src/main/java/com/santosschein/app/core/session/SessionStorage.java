package com.santosschein.app.core.session;

import androidx.annotation.Nullable;

public interface SessionStorage {

    void saveJwtToken(String token);

    @Nullable
    String getJwtToken();

    /**
     * Perfil da conta (CLIENTE ou ADMIN) do ultimo login, usado so para escolher a area exibida.
     */
    void saveUserRole(@Nullable String role);

    @Nullable
    String getUserRole();

    /**
     * Apaga o token e o perfil salvos.
     */
    void clear();

    boolean hasActiveSession();
}
