package com.santosschein.app.presentation.admin.accesslogs;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.santosschein.app.R;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.presentation.admin.AdminActivity;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.admin.users.AdminUserAdapter;
import com.santosschein.app.presentation.common.UiState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Escolha do usuario no filtro do historico, com busca por nome ou e-mail.
 */
public final class UserPickerSheet extends BottomSheetDialogFragment {

    public static final String TAG = "admin_user_picker";

    private AccessLogsViewModel viewModel;
    private AdminUserAdapter adapter;
    private TextView message;
    private List<AdminUser> allUsers = Collections.emptyList();
    private String query = "";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.sheet_admin_user_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminActivity activity = (AdminActivity) requireActivity();
        viewModel = new ViewModelProvider(activity, activity.getViewModelFactory()).get(AccessLogsViewModel.class);

        message = view.findViewById(R.id.pickerMessage);
        adapter = new AdminUserAdapter(user -> {
            viewModel.selectUser(user);
            dismiss();
        });
        RecyclerView recyclerView = view.findViewById(R.id.pickerRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        MaterialCardView allUsersCard = view.findViewById(R.id.pickerAllUsers);
        allUsersCard.setOnClickListener(v -> {
            viewModel.selectUser(null);
            dismiss();
        });

        AccessLogFilter filter = viewModel.getFilter().getValue();
        String selectedUserId = filter == null ? null : filter.getUserId();
        adapter.setSelectedUserId(selectedUserId);
        allUsersCard.setStrokeColor(requireContext().getColor(
                selectedUserId == null ? R.color.admin_primary : R.color.admin_outline_variant));

        TextInputEditText search = view.findViewById(R.id.pickerSearchInput);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                query = editable == null ? "" : editable.toString();
                render();
            }
        });

        viewModel.getUsers().observe(getViewLifecycleOwner(), this::onUsersState);
        viewModel.loadUsers();
    }

    private void onUsersState(UiState<List<AdminUser>> state) {
        if (state.isLoading()) {
            message.setVisibility(View.VISIBLE);
            message.setText(R.string.admin_loading_users);
            return;
        }
        if (state.isError()) {
            AdminActivity activity = (AdminActivity) requireActivity();
            if (activity.handleAccessError(state.getError())) {
                dismissAllowingStateLoss();
                return;
            }
            message.setVisibility(View.VISIBLE);
            message.setText(state.getErrorMessage());
            return;
        }
        if (state.isSuccess()) {
            allUsers = state.getData() == null ? Collections.emptyList() : state.getData();
            render();
        }
    }

    private void render() {
        String normalizedQuery = AdminFormatters.searchKey(query);
        List<AdminUser> visible = new ArrayList<>();
        for (AdminUser user : allUsers) {
            if (normalizedQuery.isEmpty()
                    || AdminFormatters.searchKey(user.getName()).contains(normalizedQuery)
                    || AdminFormatters.searchKey(user.getEmail()).contains(normalizedQuery)) {
                visible.add(user);
            }
        }
        adapter.submit(visible);
        message.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
        message.setText(R.string.admin_users_empty);
    }
}
