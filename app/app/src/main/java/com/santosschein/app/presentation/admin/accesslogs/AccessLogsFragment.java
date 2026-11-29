package com.santosschein.app.presentation.admin.accesslogs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.santosschein.app.R;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.presentation.admin.AdminActivity;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.common.UiState;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Historico de acessos (RF12): periodo, usuario e situacao em chips, lista dos mais recentes
 * para os mais antigos e mensagem do relatorio quando nao ha resultados.
 */
public final class AccessLogsFragment extends Fragment implements AccessLogAdapter.Listener {

    private static final String PERIOD_PICKER_TAG = "admin_period_picker";
    private static final int LOAD_MORE_THRESHOLD = 4;

    private AccessLogsViewModel viewModel;
    private AdminActivity activity;
    private AccessLogAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private View emptyView;
    private View errorView;
    private View progress;
    private TextView countText;
    private View clearButton;
    private Chip periodChip;
    private Chip userChip;
    private ChipGroup statusGroup;
    private boolean bindingFilter;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_admin_access_logs, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        activity = (AdminActivity) requireActivity();
        viewModel = new ViewModelProvider(activity, activity.getViewModelFactory()).get(AccessLogsViewModel.class);

        swipeRefresh = view.findViewById(R.id.accessLogsSwipeRefresh);
        emptyView = view.findViewById(R.id.accessLogsEmpty);
        errorView = view.findViewById(R.id.accessLogsError);
        progress = view.findViewById(R.id.accessLogsProgress);
        countText = view.findViewById(R.id.accessLogsCount);
        clearButton = view.findViewById(R.id.accessLogsClearButton);
        periodChip = view.findViewById(R.id.accessLogsPeriodChip);
        userChip = view.findViewById(R.id.accessLogsUserChip);
        statusGroup = view.findViewById(R.id.accessLogsStatusGroup);

        adapter = new AccessLogAdapter(this);
        RecyclerView recyclerView = view.findViewById(R.id.accessLogsRecyclerView);
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView list, int dx, int dy) {
                if (dy > 0 && layoutManager.findLastVisibleItemPosition()
                        >= adapter.getItemCount() - LOAD_MORE_THRESHOLD) {
                    viewModel.loadMore();
                }
            }
        });

        periodChip.setOnClickListener(v -> openPeriodPicker());
        periodChip.setOnCloseIconClickListener(v -> openPeriodPicker());
        userChip.setOnClickListener(v -> openUserPicker());
        userChip.setOnCloseIconClickListener(v -> openUserPicker());
        statusGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!bindingFilter && !checkedIds.isEmpty()) {
                viewModel.selectStatus(statusFor(checkedIds.get(0)));
            }
        });
        clearButton.setOnClickListener(v -> viewModel.clearFilters());
        view.findViewById(R.id.accessLogsEmptyClearButton).setOnClickListener(v -> viewModel.clearFilters());
        errorView.findViewById(R.id.errorRetryButton).setOnClickListener(v -> viewModel.retry());
        swipeRefresh.setColorSchemeResources(R.color.admin_primary);
        swipeRefresh.setOnRefreshListener(viewModel::refresh);

        reattachPeriodPicker();
        viewModel.getFilter().observe(getViewLifecycleOwner(), this::renderFilter);
        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
        viewModel.start();
    }

    @Override
    public void onAccessClick(AccessLog log) {
        if (getChildFragmentManager().findFragmentByTag(AccessLogDetailsSheet.TAG) == null) {
            AccessLogDetailsSheet.newInstance(log).show(getChildFragmentManager(), AccessLogDetailsSheet.TAG);
        }
    }

    @Override
    public void onRetryLoadMore() {
        viewModel.loadMore();
    }

    private void renderFilter(AccessLogFilter filter) {
        bindingFilter = true;
        periodChip.setText(AdminFormatters.period(filter.getFrom(), filter.getTo(), viewModel.today()));
        periodChip.setChecked(false);
        userChip.setText(filter.hasUser() ? filter.getUserName() : getString(R.string.admin_filter_all_users));
        userChip.setChecked(filter.hasUser());
        statusGroup.check(chipFor(filter.getStatus()));
        clearButton.setVisibility(viewModel.hasCustomFilter() ? View.VISIBLE : View.GONE);
        bindingFilter = false;
    }

    private void render(UiState<AccessLogListModel> state) {
        if (state.isLoading()) {
            progress.setVisibility(View.VISIBLE);
            swipeRefresh.setVisibility(View.INVISIBLE);
            emptyView.setVisibility(View.GONE);
            errorView.setVisibility(View.GONE);
            countText.setText("");
            return;
        }
        progress.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(false);

        if (state.isError()) {
            if (activity.handleAccessError(state.getError())) {
                return;
            }
            swipeRefresh.setVisibility(View.INVISIBLE);
            emptyView.setVisibility(View.GONE);
            errorView.setVisibility(View.VISIBLE);
            ((TextView) errorView.findViewById(R.id.errorMessage)).setText(state.getErrorMessage());
            countText.setText("");
            return;
        }

        AccessLogListModel model = state.getData();
        if (model != null && model.getLoadMoreError() != null && activity.handleAccessError(model.getLoadMoreError())) {
            return;
        }
        errorView.setVisibility(View.GONE);
        swipeRefresh.setVisibility(View.VISIBLE);
        adapter.submit(model);
        long total = model == null ? 0 : model.getTotalElements();
        countText.setText(AdminFormatters.count(total, "acesso encontrado", "acessos encontrados"));
        emptyView.setVisibility(state.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openPeriodPicker() {
        // O clique no chip alterna a marcacao; o estado visual vem sempre do filtro.
        periodChip.setChecked(false);
        if (getChildFragmentManager().findFragmentByTag(PERIOD_PICKER_TAG) != null) {
            return;
        }
        AccessLogFilter filter = viewModel.getFilter().getValue();
        LocalDate today = viewModel.today();
        MaterialDatePicker.Builder<Pair<Long, Long>> builder = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.admin_period_picker_title)
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setEnd(toUtcMillis(today))
                        .setValidator(DateValidatorPointBackward.now())
                        .build());
        if (filter != null && filter.getFrom() != null && filter.getTo() != null) {
            builder.setSelection(new Pair<>(toUtcMillis(filter.getFrom()), toUtcMillis(filter.getTo())));
        }
        MaterialDatePicker<Pair<Long, Long>> picker = builder.build();
        attachPeriodListener(picker);
        picker.show(getChildFragmentManager(), PERIOD_PICKER_TAG);
    }

    /**
     * Depois de girar a tela, o seletor aberto volta sem o listener; aqui ele e religado.
     */
    @SuppressWarnings("unchecked")
    private void reattachPeriodPicker() {
        Fragment existing = getChildFragmentManager().findFragmentByTag(PERIOD_PICKER_TAG);
        if (existing instanceof MaterialDatePicker) {
            attachPeriodListener((MaterialDatePicker<Pair<Long, Long>>) existing);
        }
    }

    private void attachPeriodListener(MaterialDatePicker<Pair<Long, Long>> picker) {
        picker.clearOnPositiveButtonClickListeners();
        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection != null && selection.first != null && selection.second != null) {
                viewModel.selectPeriod(fromUtcMillis(selection.first), fromUtcMillis(selection.second));
            }
        });
    }

    private void openUserPicker() {
        AccessLogFilter filter = viewModel.getFilter().getValue();
        userChip.setChecked(filter != null && filter.hasUser());
        if (getChildFragmentManager().findFragmentByTag(UserPickerSheet.TAG) == null) {
            new UserPickerSheet().show(getChildFragmentManager(), UserPickerSheet.TAG);
        }
    }

    /**
     * O MaterialDatePicker trabalha com meia-noite UTC de cada dia.
     */
    private static long toUtcMillis(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    private static LocalDate fromUtcMillis(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate();
    }

    @IdRes
    private static int chipFor(AccessLogStatus status) {
        if (status == AccessLogStatus.EM_ABERTO) {
            return R.id.accessLogsStatusOpen;
        }
        if (status == AccessLogStatus.LOGOUT) {
            return R.id.accessLogsStatusLogout;
        }
        if (status == AccessLogStatus.EXPIRADA) {
            return R.id.accessLogsStatusExpired;
        }
        return R.id.accessLogsStatusAll;
    }

    private static AccessLogStatus statusFor(@IdRes int chipId) {
        if (chipId == R.id.accessLogsStatusOpen) {
            return AccessLogStatus.EM_ABERTO;
        }
        if (chipId == R.id.accessLogsStatusLogout) {
            return AccessLogStatus.LOGOUT;
        }
        if (chipId == R.id.accessLogsStatusExpired) {
            return AccessLogStatus.EXPIRADA;
        }
        return null;
    }
}
