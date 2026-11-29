package com.santosschein.app.presentation.admin;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.santosschein.app.MainActivity;
import com.santosschein.app.R;
import com.santosschein.app.SantosScheinApplication;
import com.santosschein.app.core.config.AppContainer;
import com.santosschein.app.core.error.AppError;
import com.santosschein.app.core.error.ErrorType;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.UserRole;
import com.santosschein.app.presentation.admin.accesslogs.AccessLogsViewModel;
import com.santosschein.app.presentation.common.AppViewModelFactory;

/**
 * Area do administrador no aplicativo (Parte 3, RF12): painel, historico de acessos, usuarios e conta.
 * Fica separada das telas do cliente e usa o tema Material 3 da area administrativa.
 * A permissao continua sendo verificada pela API em cada consulta.
 */
public final class AdminActivity extends AppCompatActivity {

    private static final String KEY_CURRENT_TAB = "admin_current_tab";

    private AppContainer appContainer;
    private BottomNavigationView bottomNavigation;
    private AdminTab currentTab = AdminTab.DASHBOARD;

    private final OnBackPressedCallback backToDashboard = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            selectTab(AdminTab.DASHBOARD);
        }
    };

    public static Intent newIntent(Context context) {
        return new Intent(context, AdminActivity.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        appContainer = ((SantosScheinApplication) getApplication()).getAppContainer();
        if (!appContainer.getSessionManager().hasActiveSession()) {
            openMainActivity();
            return;
        }

        // Desenha atras das barras do sistema e aplica os recuos (Android 15+ ja exige isso).
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_admin);
        View container = findViewById(R.id.adminFragmentContainer);
        ViewCompat.setOnApplyWindowInsetsListener(container, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, 0);
            return insets;
        });

        bottomNavigation = findViewById(R.id.adminBottomNavigation);
        bottomNavigation.setOnItemSelectedListener(item -> {
            AdminTab tab = AdminTab.fromMenuItem(item.getItemId());
            if (tab == null) {
                return false;
            }
            showTab(tab);
            return true;
        });
        bottomNavigation.setOnItemReselectedListener(item -> {
            // Tocar de novo na aba atual nao recria a tela.
        });
        getOnBackPressedDispatcher().addCallback(this, backToDashboard);

        if (savedInstanceState == null) {
            showTab(AdminTab.DASHBOARD);
        } else {
            String saved = savedInstanceState.getString(KEY_CURRENT_TAB);
            currentTab = saved == null ? AdminTab.DASHBOARD : AdminTab.valueOf(saved);
            backToDashboard.setEnabled(currentTab != AdminTab.DASHBOARD);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_CURRENT_TAB, currentTab.name());
    }

    public AppContainer getAppContainer() {
        return appContainer;
    }

    public ViewModelProvider.Factory getViewModelFactory() {
        return new AppViewModelFactory(appContainer);
    }

    public void selectTab(AdminTab tab) {
        if (bottomNavigation.getSelectedItemId() == tab.getMenuItemId()) {
            showTab(tab);
        } else {
            bottomNavigation.setSelectedItemId(tab.getMenuItemId());
        }
    }

    /**
     * Abre o historico ja filtrado (por exemplo, a partir do painel ou de um usuario).
     */
    public void openAccessLogs(AccessLogFilter filter) {
        new ViewModelProvider(this, getViewModelFactory()).get(AccessLogsViewModel.class).applyFilter(filter);
        selectTab(AdminTab.ACCESS_LOGS);
    }

    /**
     * Trata as respostas de permissao da API administrativa.
     * 401: a sessao venceu ou foi encerrada; volta ao login ("Sessao expirada").
     * 403: a conta nao tem mais o perfil ADMIN; volta a area do cliente com o aviso do relatorio.
     *
     * @return true quando o erro foi tratado aqui (a tela nao precisa mostrar nada).
     */
    public boolean handleAccessError(@Nullable AppError error) {
        if (error == null || isFinishing()) {
            return false;
        }
        if (error.getType() == ErrorType.UNAUTHORIZED) {
            appContainer.getSessionManager().clearSession();
            openMainActivity();
            return true;
        }
        if (error.getType() == ErrorType.FORBIDDEN) {
            appContainer.getSessionManager().saveUserRole(UserRole.CLIENTE.name());
            appContainer.getSessionManager().postNotice(error.getMessage());
            openMainActivity();
            return true;
        }
        return false;
    }

    /**
     * Saida da conta concluida (com ou sem confirmacao do servidor): volta ao login com o aviso.
     */
    public void onLoggedOut(@Nullable String notice) {
        appContainer.getSessionManager().postNotice(notice);
        openMainActivity();
    }

    private void showTab(AdminTab tab) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction().setReorderingAllowed(true);
        for (AdminTab candidate : AdminTab.values()) {
            Fragment fragment = fragmentManager.findFragmentByTag(candidate.getTag());
            if (candidate == tab) {
                if (fragment == null) {
                    transaction.add(R.id.adminFragmentContainer, candidate.createFragment(), candidate.getTag());
                } else {
                    transaction.show(fragment);
                }
            } else if (fragment != null && !fragment.isHidden()) {
                transaction.hide(fragment);
            }
        }
        transaction.commit();
        currentTab = tab;
        backToDashboard.setEnabled(tab != AdminTab.DASHBOARD);
    }

    /**
     * A MainActivity decide o destino pela sessao salva: login (sem sessao) ou area do cliente.
     */
    private void openMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
