package com.santosschein.app.domain.usecase;

import com.santosschein.app.core.session.SessionStorage;
import com.santosschein.app.domain.model.InitialDestination;
import com.santosschein.app.domain.model.UserRole;

public final class GetInitialAppDestinationUseCase {

    private final SessionStorage sessionStorage;

    public GetInitialAppDestinationUseCase(SessionStorage sessionStorage) {
        this.sessionStorage = sessionStorage;
    }

    /**
     * Sem token: login. Com token, abre a area do perfil salvo no ultimo login; a primeira chamada
     * a API confirma a sessao (401 volta ao login) e a permissao (403 volta a area do cliente).
     */
    public InitialDestination execute() {
        if (!sessionStorage.hasActiveSession()) {
            return InitialDestination.LOGIN;
        }
        if (UserRole.from(sessionStorage.getUserRole()) == UserRole.ADMIN) {
            return InitialDestination.ADMIN;
        }
        return InitialDestination.HOME;
    }
}
