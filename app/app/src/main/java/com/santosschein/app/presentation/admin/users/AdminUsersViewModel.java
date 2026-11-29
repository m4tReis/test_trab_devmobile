package com.santosschein.app.presentation.admin.users;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.santosschein.app.core.util.Result;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.model.UserRole;
import com.santosschein.app.domain.usecase.GetAdminUsersUseCase;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.common.UiState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lista de contas da area administrativa, com busca por nome/e-mail e filtro por perfil.
 */
public final class AdminUsersViewModel extends ViewModel {

    private final GetAdminUsersUseCase getAdminUsersUseCase;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final MutableLiveData<UiState<List<AdminUser>>> state = new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<List<AdminUser>> visibleUsers = new MutableLiveData<>(Collections.emptyList());
    private List<AdminUser> allUsers = Collections.emptyList();
    private String query = "";
    private UserRole roleFilter;

    public AdminUsersViewModel(GetAdminUsersUseCase getAdminUsersUseCase) {
        this.getAdminUsersUseCase = getAdminUsersUseCase;
    }

    /**
     * Situacao da consulta (carregando, erro...) com a lista completa de contas.
     */
    public LiveData<UiState<List<AdminUser>>> getState() {
        return state;
    }

    /**
     * Contas que atendem a busca e ao filtro de perfil.
     */
    public LiveData<List<AdminUser>> getVisibleUsers() {
        return visibleUsers;
    }

    public void start() {
        UiState<List<AdminUser>> current = state.getValue();
        if (current == null || current.getStatus() == UiState.Status.IDLE) {
            load();
        }
    }

    public void load() {
        UiState<List<AdminUser>> current = state.getValue();
        if (current == null || !current.isSuccess()) {
            state.setValue(UiState.loading());
        }
        executorService.execute(() -> {
            Result<List<AdminUser>> result = getAdminUsersUseCase.execute();
            if (result.isSuccess()) {
                List<AdminUser> users = result.getData() == null ? Collections.emptyList() : result.getData();
                state.postValue(UiState.success(users));
            } else {
                state.postValue(UiState.error(result.getError()));
            }
        });
    }

    /**
     * Chamado pela tela quando a lista completa muda (na thread principal).
     */
    public void onUsersLoaded(List<AdminUser> users) {
        allUsers = users == null ? Collections.emptyList() : users;
        applyFilters();
    }

    public void setQuery(String newQuery) {
        query = newQuery == null ? "" : newQuery;
        applyFilters();
    }

    public void setRoleFilter(UserRole role) {
        roleFilter = role;
        applyFilters();
    }

    /**
     * Busca sem diferenciar maiusculas nem acentos ("joao" encontra "João").
     */
    private void applyFilters() {
        String normalizedQuery = AdminFormatters.searchKey(query);
        List<AdminUser> result = new ArrayList<>();
        for (AdminUser user : allUsers) {
            if (roleFilter != null && user.getRole() != roleFilter) {
                continue;
            }
            if (!normalizedQuery.isEmpty()
                    && !AdminFormatters.searchKey(user.getName()).contains(normalizedQuery)
                    && !AdminFormatters.searchKey(user.getEmail()).contains(normalizedQuery)) {
                continue;
            }
            result.add(user);
        }
        visibleUsers.setValue(result);
    }

    @Override
    protected void onCleared() {
        executorService.shutdownNow();
    }
}
