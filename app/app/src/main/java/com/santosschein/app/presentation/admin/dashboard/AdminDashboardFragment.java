package com.santosschein.app.presentation.admin.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.santosschein.app.R;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogFilter;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.domain.model.AccessSummary;
import com.santosschein.app.domain.model.User;
import com.santosschein.app.presentation.admin.AdminActivity;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.admin.AdminTab;
import com.santosschein.app.presentation.admin.AdminViews;
import com.santosschein.app.presentation.admin.accesslogs.AccessLogDetailsSheet;
import com.santosschein.app.presentation.admin.accesslogs.AccessLogViewBinder;
import com.santosschein.app.presentation.common.UiState;
import com.santosschein.app.presentation.profile.ProfileViewModel;

/**
 * Painel do administrador: visao geral dos acessos no periodo e atalhos para o historico.
 */
public final class AdminDashboardFragment extends Fragment {

    private AdminDashboardViewModel viewModel;
    private AdminActivity activity;
    private SwipeRefreshLayout swipeRefresh;
    private View errorView;
    private View progress;
    private TextView greeting;
    private TextView avatar;
    private TextView heroLabel;
    private TextView heroTotal;
    private TextView heroTotalSuffix;
    private TextView heroUsers;
    private View heroBar;
    private View heroBarOpen;
    private View heroBarLogout;
    private View heroBarExpired;
    private TextView heroLegendOpen;
    private TextView heroLegendLogout;
    private TextView heroLegendExpired;
    private View statusOpenCard;
    private View statusLogoutCard;
    private View statusExpiredCard;
    private TextView usersCount;
    private TextView usersSummary;
    private LinearLayout recentContainer;
    private View recentEmpty;
    private DashboardModel currentModel;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_admin_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        activity = (AdminActivity) requireActivity();
        ViewModelProvider provider = new ViewModelProvider(activity, activity.getViewModelFactory());
        viewModel = provider.get(AdminDashboardViewModel.class);
        ProfileViewModel profileViewModel = provider.get(ProfileViewModel.class);

        bindViews(view);
        AdminViews.clipToRoundedBackground(view.findViewById(R.id.dashboardHero));
        AdminViews.clipToRoundedBackground(heroBar);
        ((TextView) view.findViewById(R.id.dashboardDate)).setText(AdminFormatters.longDay(viewModel.today()));

        setUpStatusCard(statusOpenCard, AccessLogStatus.EM_ABERTO, R.string.admin_status_card_open);
        setUpStatusCard(statusLogoutCard, AccessLogStatus.LOGOUT, R.string.admin_status_card_logout);
        setUpStatusCard(statusExpiredCard, AccessLogStatus.EXPIRADA, R.string.admin_status_card_expired);

        MaterialButtonToggleGroup periodGroup = view.findViewById(R.id.dashboardPeriodGroup);
        periodGroup.check(buttonFor(viewModel.getPeriod()));
        periodGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                viewModel.selectPeriod(periodFor(checkedId));
            }
        });

        view.findViewById(R.id.dashboardUsersCard).setOnClickListener(v -> activity.selectTab(AdminTab.USERS));
        view.findViewById(R.id.dashboardSeeAllButton).setOnClickListener(v -> openAccessLogs(null));
        avatar.setOnClickListener(v -> activity.selectTab(AdminTab.ACCOUNT));
        swipeRefresh.setColorSchemeResources(R.color.admin_primary);
        swipeRefresh.setOnRefreshListener(viewModel::load);
        errorView.findViewById(R.id.errorRetryButton).setOnClickListener(v -> viewModel.load());

        profileViewModel.getProfileState().observe(getViewLifecycleOwner(), state -> {
            if (state.isSuccess() && state.getData() != null) {
                renderProfile(state.getData());
            }
        });
        UiState<User> profile = profileViewModel.getProfileState().getValue();
        if (profile == null || profile.getStatus() == UiState.Status.IDLE || profile.isError()) {
            profileViewModel.load();
        }

        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
        UiState<DashboardModel> current = viewModel.getState().getValue();
        if (current == null || current.getStatus() == UiState.Status.IDLE) {
            viewModel.load();
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && viewModel != null) {
            // Volta ao painel: atualiza os numeros sem tirar o conteudo da tela.
            viewModel.load();
        }
    }

    private void bindViews(View view) {
        swipeRefresh = view.findViewById(R.id.dashboardSwipeRefresh);
        errorView = view.findViewById(R.id.dashboardError);
        progress = view.findViewById(R.id.dashboardProgress);
        greeting = view.findViewById(R.id.dashboardGreeting);
        avatar = view.findViewById(R.id.dashboardAvatar);
        heroLabel = view.findViewById(R.id.heroLabel);
        heroTotal = view.findViewById(R.id.heroTotal);
        heroTotalSuffix = view.findViewById(R.id.heroTotalSuffix);
        heroUsers = view.findViewById(R.id.heroUsers);
        heroBar = view.findViewById(R.id.heroBar);
        heroBarOpen = view.findViewById(R.id.heroBarOpen);
        heroBarLogout = view.findViewById(R.id.heroBarLogout);
        heroBarExpired = view.findViewById(R.id.heroBarExpired);
        heroLegendOpen = view.findViewById(R.id.heroLegendOpen);
        heroLegendLogout = view.findViewById(R.id.heroLegendLogout);
        heroLegendExpired = view.findViewById(R.id.heroLegendExpired);
        statusOpenCard = view.findViewById(R.id.statusOpenCard);
        statusLogoutCard = view.findViewById(R.id.statusLogoutCard);
        statusExpiredCard = view.findViewById(R.id.statusExpiredCard);
        usersCount = view.findViewById(R.id.dashboardUsersCount);
        usersSummary = view.findViewById(R.id.dashboardUsersSummary);
        recentContainer = view.findViewById(R.id.dashboardRecentContainer);
        recentEmpty = view.findViewById(R.id.dashboardRecentEmpty);
    }

    private void setUpStatusCard(View card, AccessLogStatus status, int labelRes) {
        AdminViews.bindStatusIcon(card.findViewById(R.id.statusCardIcon), status);
        ((TextView) card.findViewById(R.id.statusCardLabel)).setText(labelRes);
        card.setOnClickListener(v -> openAccessLogs(status));
    }

    private void openAccessLogs(@Nullable AccessLogStatus status) {
        AccessLogFilter base = currentModel == null
                ? AccessLogFilter.defaultFor(viewModel.today())
                : new AccessLogFilter(currentModel.getFrom(), currentModel.getTo(), null, null, null);
        activity.openAccessLogs(base.withStatus(status));
    }

    private void renderProfile(User user) {
        String firstName = AdminFormatters.firstName(user.getFullName());
        greeting.setText(firstName.isEmpty()
                ? getString(R.string.admin_greeting_default)
                : getString(R.string.admin_greeting, firstName));
        AdminViews.bindAvatar(avatar, user.getFullName());
    }

    private void render(UiState<DashboardModel> state) {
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

        if (state.isSuccess() && state.getData() != null) {
            errorView.setVisibility(View.GONE);
            swipeRefresh.setVisibility(View.VISIBLE);
            renderModel(state.getData());
        }
    }

    private void renderModel(DashboardModel model) {
        currentModel = model;
        AccessSummary summary = model.getSummary();

        heroLabel.setText(heroLabelFor(model.getPeriod()));
        heroTotal.setText(String.valueOf(summary.getTotal()));
        heroTotalSuffix.setText(summary.getTotal() == 1
                ? R.string.admin_hero_total_suffix_one
                : R.string.admin_hero_total_suffix_other);
        long activeUsers = summary.getActiveUsers();
        if (activeUsers == 0) {
            heroUsers.setText(R.string.admin_hero_users_none);
        } else if (activeUsers == 1) {
            heroUsers.setText(R.string.admin_hero_users_one);
        } else {
            heroUsers.setText(getString(R.string.admin_hero_users_other, (int) activeUsers));
        }

        setWeight(heroBarOpen, summary.getOpen());
        setWeight(heroBarLogout, summary.getLoggedOut());
        setWeight(heroBarExpired, summary.getExpired());
        heroBar.setContentDescription(getString(
                R.string.admin_status_bar_description,
                (int) summary.getOpen(),
                (int) summary.getLoggedOut(),
                (int) summary.getExpired()
        ));
        heroLegendOpen.setText(summary.getOpen() + " em aberto");
        heroLegendLogout.setText(AdminFormatters.count(summary.getLoggedOut(), "saída", "saídas"));
        heroLegendExpired.setText(AdminFormatters.count(summary.getExpired(), "expirada", "expiradas"));

        setCount(statusOpenCard, summary.getOpen());
        setCount(statusLogoutCard, summary.getLoggedOut());
        setCount(statusExpiredCard, summary.getExpired());

        int clients = model.getRegisteredUsers() - model.getAdministrators();
        usersCount.setText(String.valueOf(model.getRegisteredUsers()));
        usersSummary.setText(getString(
                R.string.admin_users_card_summary,
                AdminFormatters.count(clients, "cliente", "clientes"),
                AdminFormatters.count(model.getAdministrators(), "administrador", "administradores")
        ));

        recentContainer.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (AccessLog log : model.getRecentAccesses()) {
            View item = inflater.inflate(R.layout.item_admin_access_log, recentContainer, false);
            AccessLogViewBinder.bind(item, log);
            item.setOnClickListener(v -> AccessLogDetailsSheet.newInstance(log)
                    .show(getChildFragmentManager(), AccessLogDetailsSheet.TAG));
            recentContainer.addView(item);
        }
        recentEmpty.setVisibility(model.getRecentAccesses().isEmpty() ? View.VISIBLE : View.GONE);
    }

    private static void setWeight(View segment, long value) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) segment.getLayoutParams();
        params.weight = value;
        segment.setLayoutParams(params);
        segment.setVisibility(value > 0 ? View.VISIBLE : View.GONE);
    }

    private static void setCount(View card, long value) {
        ((TextView) card.findViewById(R.id.statusCardCount)).setText(String.valueOf(value));
    }

    private static int heroLabelFor(DashboardPeriod period) {
        switch (period) {
            case TODAY:
                return R.string.admin_hero_label_today;
            case LAST_30_DAYS:
                return R.string.admin_hero_label_30_days;
            case LAST_7_DAYS:
            default:
                return R.string.admin_hero_label_7_days;
        }
    }

    @IdRes
    private static int buttonFor(DashboardPeriod period) {
        switch (period) {
            case TODAY:
                return R.id.dashboardPeriodToday;
            case LAST_30_DAYS:
                return R.id.dashboardPeriod30Days;
            case LAST_7_DAYS:
            default:
                return R.id.dashboardPeriod7Days;
        }
    }

    private static DashboardPeriod periodFor(@IdRes int buttonId) {
        if (buttonId == R.id.dashboardPeriodToday) {
            return DashboardPeriod.TODAY;
        }
        if (buttonId == R.id.dashboardPeriod30Days) {
            return DashboardPeriod.LAST_30_DAYS;
        }
        return DashboardPeriod.LAST_7_DAYS;
    }
}
