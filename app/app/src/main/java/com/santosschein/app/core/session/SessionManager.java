package com.santosschein.app.core.session;

import androidx.annotation.Nullable;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class SessionManager {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ADMIN_ROLE = "ADMIN";

    private final SessionStorage sessionStorage;

    /**
     * Marca que a sessao foi recusada pelo servidor (401), para a tela de login avisar
     * "Sessao expirada. Entre novamente." em vez de abrir sem explicacao.
     */
    private final AtomicBoolean sessionExpiredNoticePending = new AtomicBoolean(false);

    /**
     * Aviso para a proxima tela aberta (por exemplo, ao sair da area administrativa).
     */
    private final AtomicReference<String> pendingNotice = new AtomicReference<>();

    public void saveAuthorizationHeader(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.trim().isEmpty()) {
            return;
        }

        String token = authorizationHeader.trim();
        if (token.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            token = token.substring(BEARER_PREFIX.length()).trim();
        }
        saveJwtToken(token);
    }

    public void saveJwtToken(String token) {
        if (token != null && !token.trim().isEmpty()) {
            sessionExpiredNoticePending.set(false);
            sessionStorage.saveJwtToken(token.trim());
        }
    }

    public String getJwtToken() {
        return sessionStorage.getJwtToken();
    }

    public boolean hasActiveSession() {
        return sessionStorage.hasActiveSession();
    }

    /**
     * Guarda o perfil (CLIENTE ou ADMIN) informado pelo servidor para a sessao atual.
     */
    public void saveUserRole(@Nullable String role) {
        sessionStorage.saveUserRole(role);
    }

    @Nullable
    public String getUserRole() {
        return sessionStorage.getUserRole();
    }

    public boolean isAdminSession() {
        return hasActiveSession() && ADMIN_ROLE.equalsIgnoreCase(sessionStorage.getUserRole());
    }

    public void clearSession() {
        sessionStorage.clear();
    }

    /**
     * O servidor recusou o token salvo (sessao vencida ou encerrada em outro lugar).
     */
    public void markSessionExpired() {
        boolean hadSession = sessionStorage.hasActiveSession();
        sessionStorage.clear();
        if (hadSession) {
            sessionExpiredNoticePending.set(true);
        }
    }

    /**
     * @return true uma unica vez depois de {@link #markSessionExpired()}.
     */
    public boolean consumeSessionExpiredNotice() {
        return sessionExpiredNoticePending.getAndSet(false);
    }

    /**
     * Agenda um aviso para a proxima tela que chamar {@link #consumeNotice()}.
     */
    public void postNotice(@Nullable String message) {
        pendingNotice.set(message == null || message.trim().isEmpty() ? null : message);
    }

    /**
     * @return o aviso pendente uma unica vez, ou nulo.
     */
    @Nullable
    public String consumeNotice() {
        return pendingNotice.getAndSet(null);
    }
}
