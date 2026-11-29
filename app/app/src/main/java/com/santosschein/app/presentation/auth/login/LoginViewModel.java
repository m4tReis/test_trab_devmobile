package com.santosschein.app.presentation.auth.login;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AuthSession;
import com.santosschein.app.domain.model.User;
import com.santosschein.app.domain.usecase.GetProfileUseCase;
import com.santosschein.app.domain.usecase.LoginUseCase;
import com.santosschein.app.presentation.common.UiState;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class LoginViewModel extends ViewModel {

    private final LoginUseCase loginUseCase;
    @Nullable
    private final GetProfileUseCase getProfileUseCase;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final MutableLiveData<UiState<AuthSession>> loginState = new MutableLiveData<>(UiState.idle());

    public LoginViewModel(LoginUseCase loginUseCase) {
        this(loginUseCase, null);
    }

    /**
     * @param getProfileUseCase consulta o perfil (CLIENTE ou ADMIN) logo apos o login, quando a
     *                          resposta do login nao traz o usuario, para abrir a area certa.
     */
    public LoginViewModel(LoginUseCase loginUseCase, @Nullable GetProfileUseCase getProfileUseCase) {
        this.loginUseCase = loginUseCase;
        this.getProfileUseCase = getProfileUseCase;
    }

    public LiveData<UiState<AuthSession>> getLoginState() {
        return loginState;
    }

    public void login(String email, String password) {
        loginState.setValue(UiState.loading());
        executorService.execute(() -> {
            Result<AuthSession> result = loginUseCase.execute(email, password);
            if (!result.isSuccess()) {
                loginState.postValue(UiState.error(result.getError()));
                return;
            }
            loginState.postValue(UiState.success(withProfile(result.getData())));
        });
    }

    /**
     * Sem o perfil (por exemplo, falha de rede logo apos o login), segue para a area do cliente:
     * o usuario continua autenticado e a sessao ja foi registrada no servidor.
     */
    private AuthSession withProfile(AuthSession session) {
        if (session == null || session.getUser() != null || getProfileUseCase == null) {
            return session;
        }
        Result<User> profile = getProfileUseCase.execute();
        if (!profile.isSuccess() || profile.getData() == null) {
            return session;
        }
        return new AuthSession(session.getJwtToken(), profile.getData());
    }

    @Override
    protected void onCleared() {
        executorService.shutdownNow();
    }
}
