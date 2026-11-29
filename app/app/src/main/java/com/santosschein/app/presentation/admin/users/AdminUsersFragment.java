package com.santosschein.app.presentation.admin.users;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.santosschein.app.R;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.domain.model.UserRole;
import com.santosschein.app.presentation.admin.AdminActivity;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.common.UiState;

import java.util.List;

/**
 * Contas cadastradas, com busca e filtro por perfil. Tocar em uma conta abre o historico dela.
 */
public final class AdminUsersFragment extends Fragment {

    private AdminUsersViewModel viewModel;
    private AdminActivity activity;
    private AdminUserAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private View progress;
    private View errorView;
    private View emptyView;
    private TextView subtitle;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_admin_users, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        activity = (AdminActivity) requireActivity();
        viewModel = new ViewModelProvider(activity, activity.getViewModelFactory()).get(AdminUsersViewModel.class);

        swipeRefresh = view.findViewById(R.id.usersSwipeRefresh);
        progress = view.findViewById(R.id.usersProgress);
        errorView = view.findViewById(R.id.usersError);
        emptyView = view.findViewById(R.id.usersEmpty);
        subtitle = view.findViewById(R.id.usersSubtitle);

        // Historico completo da conta escolhida (todo o periodo).
        adapter = new AdminUserAdapter(user -> activity.openAccessLogs(
                new AccessLogFilter(null, null, user.getId(), user.getName(), null)));
        RecyclerView recyclerView = view.findViewById(R.id.usersRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        TextInputEditText search = view.findViewById(R.id.usersSearchInput);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                viewModel.setQuery(editable == null ? "" : editable.toString());
            }
        });

        ChipGroup roleGroup = view.findViewById(R.id.usersRoleGroup);
        roleGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int checked = checkedIds.isEmpty() ? R.id.usersRoleAll : checkedIds.get(0);
            if (checked == R.id.usersRoleClients) {
                viewModel.setRoleFilter(UserRole.CLIENTE);
            } else if (checked == R.id.usersRoleAdmins) {
                viewModel.setRoleFilter(UserRole.ADMIN);
            } else {
                viewModel.setRoleFilter(null);
            }
        });

        swipeRefresh.setColorSchemeResources(R.color.admin_primary);
        swipeRefresh.setOnRefreshListener(viewModel::load);
        errorView.findViewById(R.id.errorRetryButton).setOnClickListener(v -> viewModel.load());

        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
        viewModel.getVisibleUsers().observe(getViewLifecycleOwner(), users -> {
            adapter.submit(users);
            UiState<List<AdminUser>> state = viewModel.getState().getValue();
            boolean loaded = state != null && state.isSuccess();
            emptyView.setVisibility(loaded && users.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.start();
    }

    private void render(UiState<List<AdminUser>> state) {
        if (state.isLoading()) {
            progress.setVisibility(View.VISIBLE);
            swipeRefresh.setVisibility(View.INVISIBLE);
            errorView.setVisibility(View.GONE);
            return;
        }
        progress.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(false);

        if (state.isError()) {
            if (activity.handleAccessError(state.getError())) {
                return;
            }
            swipeRefresh.setVisibility(View.INVISIBLE);
            errorView.setVisibility(View.VISIBLE);
            ((TextView) errorView.findViewById(R.id.errorMessage)).setText(state.getErrorMessage());
            return;
        }

        if (state.isSuccess()) {
            errorView.setVisibility(View.GONE);
            swipeRefresh.setVisibility(View.VISIBLE);
            List<AdminUser> users = state.getData();
            int total = users == null ? 0 : users.size();
            int administrators = 0;
            if (users != null) {
                for (AdminUser user : users) {
                    if (user.isAdmin()) {
                        administrators++;
                    }
                }
            }
            subtitle.setText(AdminFormatters.count(total, "conta", "contas") + " · "
                    + AdminFormatters.count(administrators, "administrador", "administradores"));
            viewModel.onUsersLoaded(users);
        }
    }
}
