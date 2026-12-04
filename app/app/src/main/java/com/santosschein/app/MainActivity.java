package com.santosschein.app;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.santosschein.app.core.config.AppContainer;
import com.santosschein.app.domain.model.InitialDestination;
import com.santosschein.app.presentation.admin.AdminActivity;
import com.santosschein.app.presentation.navigation.AppDestination;
import com.santosschein.app.presentation.navigation.FragmentAppNavigator;

public class MainActivity extends AppCompatActivity {

    private static final String KEY_CURRENT_DESTINATION = "current_destination";

    private AppContainer appContainer;
    private FragmentAppNavigator navigator;
    private BottomNavigationView bottomNavigationView;
    private View rootView;
    private AppDestination currentDestination;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        appContainer = ((SantosScheinApplication) getApplication()).getAppContainer();

        InitialDestination initialDestination = null;
        if (savedInstanceState == null) {
            initialDestination = appContainer.getInitialAppDestinationUseCase().execute();
            if (initialDestination == InitialDestination.ADMIN) {
                // Sessao de administrador salva: abre direto a area administrativa.
                openAdminArea();
                return;
            }
        }

        setContentView(R.layout.activity_main);
        navigator = new FragmentAppNavigator(getSupportFragmentManager(), R.id.fragment_container);
        bottomNavigationView = findViewById(R.id.bottomNavigationView);
        applySystemBarInsets();
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_home) {
                navigateTo(AppDestination.HOME);
                return true;
            }
            if (itemId == R.id.navigation_create_reservation) {
                navigateTo(AppDestination.RESERVATION_CREATE);
                return true;
            }
            if (itemId == R.id.navigation_reservations) {
                navigateTo(AppDestination.RESERVATIONS);
                return true;
            }
            if (itemId == R.id.navigation_profile) {
                navigateTo(AppDestination.PROFILE);
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            navigateTo(toAppDestination(initialDestination));
        } else {
            String destinationName = savedInstanceState.getString(KEY_CURRENT_DESTINATION);
            if (destinationName != null) {
                currentDestination = AppDestination.valueOf(destinationName);
                updateBottomNavigation(currentDestination);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (currentDestination != null) {
            outState.putString(KEY_CURRENT_DESTINATION, currentDestination.name());
        }
    }

    public AppContainer getAppContainer() {
        return appContainer;
    }

    public void navigateTo(AppDestination destination) {
        if (destination == AppDestination.ADMIN) {
            openAdminArea();
            return;
        }
        navigator.navigateTo(destination);
        currentDestination = destination;
        updateBottomNavigation(destination);
    }

    /**
     * Com targetSdk 35+, o Android 15+ desenha o app atras das barras do sistema. A faixa da barra de
     * status mostra o azul do tema (fundo da raiz) e o conteudo comeca logo abaixo dela. Sem a navegacao
     * inferior (login e cadastro), o conteudo tambem desvia da barra de navegacao e do teclado.
     */
    private void applySystemBarInsets() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat barsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        barsController.setAppearanceLightStatusBars(false);
        barsController.setAppearanceLightNavigationBars(true);

        rootView = findViewById(R.id.mainRoot);
        View container = findViewById(R.id.fragment_container);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets keyboard = insets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, 0);
            boolean bottomNavigationVisible = bottomNavigationView.getVisibility() == View.VISIBLE;
            container.setPadding(0, 0, 0, bottomNavigationVisible ? 0 : Math.max(bars.bottom, keyboard.bottom));
            // A navegacao inferior aplica sozinha o recuo da barra de navegacao.
            return insets;
        });
    }

    /**
     * RF12 no app: a area administrativa tem tela e navegacao proprias (AdminActivity).
     */
    private void openAdminArea() {
        startActivity(AdminActivity.newIntent(this));
        finish();
    }

    public void navigateBack() {
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            getSupportFragmentManager().popBackStack();
        } else {
            navigateTo(AppDestination.HOME);
        }
    }

    private AppDestination toAppDestination(InitialDestination initialDestination) {
        if (initialDestination == InitialDestination.HOME) {
            return AppDestination.HOME;
        }
        if (initialDestination == InitialDestination.ADMIN) {
            return AppDestination.ADMIN;
        }
        return AppDestination.LOGIN;
    }

    private void updateBottomNavigation(AppDestination destination) {
        boolean authenticatedArea = destination != AppDestination.LOGIN && destination != AppDestination.REGISTER;
        bottomNavigationView.setVisibility(authenticatedArea ? View.VISIBLE : View.GONE);
        if (rootView != null) {
            // O recuo inferior do conteudo depende de a navegacao estar visivel.
            ViewCompat.requestApplyInsets(rootView);
        }
        int menuItemId = menuItemIdFor(destination);
        if (menuItemId != 0) {
            bottomNavigationView.getMenu().findItem(menuItemId).setChecked(true);
        }
    }

    private int menuItemIdFor(AppDestination destination) {
        switch (destination) {
            case HOME:
                return R.id.navigation_home;
            case RESERVATION_CREATE:
                return R.id.navigation_create_reservation;
            case RESERVATIONS:
            case RESERVATION_UPCOMING:
            case RESERVATION_PAST:
                return R.id.navigation_reservations;
            case PROFILE:
                return R.id.navigation_profile;
            case LOGIN:
            case REGISTER:
            default:
                return 0;
        }
    }
}
