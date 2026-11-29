package com.santosschein.app.presentation.admin.account;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.santosschein.app.R;
import com.santosschein.app.core.config.AppConfig;
import com.santosschein.app.domain.model.User;
import com.santosschein.app.presentation.admin.AdminActivity;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.admin.AdminViews;
import com.santosschein.app.presentation.common.UiState;
import com.santosschein.app.presentation.profile.ProfileViewModel;

/**
 * Conta do administrador: dados da sessao e saida pelo mesmo fluxo de log das demais contas.
 */
public final class AdminAccountFragment extends Fragment {

    private ProfileViewModel viewModel;
    private AdminActivity activity;
    private View logoutButton;
    private View progress;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_admin_account, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        activity = (AdminActivity) requireActivity();
        viewModel = new ViewModelProvider(activity, activity.getViewModelFactory()).get(ProfileViewModel.class);

        AdminViews.clipToRoundedBackground(view.findViewById(R.id.accountHero));
        logoutButton = view.findViewById(R.id.accountLogoutButton);
        progress = view.findViewById(R.id.accountProgress);

        AppConfig appConfig = activity.getAppContainer().getAppConfig();
        ((TextView) view.findViewById(R.id.accountServer)).setText(appConfig.isMockMode()
                ? getString(R.string.admin_account_server_mock)
                : appConfig.getApiBaseUrl());

        logoutButton.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setIcon(R.drawable.ic_admin_logout)
                .setTitle(R.string.admin_logout_confirm_title)
                .setMessage(R.string.admin_logout_confirm_message)
                .setNegativeButton(R.string.admin_cancel, null)
                .setPositiveButton(R.string.admin_account_logout, (dialog, which) -> viewModel.logout())
                .show());

        viewModel.getProfileState().observe(getViewLifecycleOwner(), state -> {
            if (state.isSuccess() && state.getData() != null) {
                renderProfile(view, state.getData());
            } else if (state.isError() && !activity.handleAccessError(state.getError())) {
                Snackbar.make(view, state.getErrorMessage(), Snackbar.LENGTH_LONG).show();
            }
        });
        UiState<User> profile = viewModel.getProfileState().getValue();
        if (profile == null || profile.getStatus() == UiState.Status.IDLE || profile.isError()) {
            viewModel.load();
        }

        viewModel.getLogoutState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.isLoading();
            logoutButton.setEnabled(!loading);
            progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            if (state.isSuccess()) {
                activity.onLoggedOut(getString(R.string.admin_logout_done));
            } else if (state.isError()) {
                // A sessao local ja foi apagada; o aviso explica que o servidor nao confirmou a saida.
                activity.onLoggedOut(state.getErrorMessage());
            }
        });
    }

    private void renderProfile(View view, User user) {
        AdminViews.tint(view.findViewById(R.id.accountAvatar), R.color.admin_on_hero, R.color.admin_hero_start);
        ((TextView) view.findViewById(R.id.accountAvatar)).setText(AdminFormatters.initials(user.getFullName()));
        ((TextView) view.findViewById(R.id.accountName)).setText(user.getFullName());
        ((TextView) view.findViewById(R.id.accountEmail)).setText(user.getEmail());
    }
}
