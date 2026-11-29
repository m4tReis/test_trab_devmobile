package com.santosschein.app.presentation.admin;

import androidx.annotation.IdRes;
import androidx.fragment.app.Fragment;

import com.santosschein.app.R;
import com.santosschein.app.presentation.admin.account.AdminAccountFragment;
import com.santosschein.app.presentation.admin.accesslogs.AccessLogsFragment;
import com.santosschein.app.presentation.admin.dashboard.AdminDashboardFragment;
import com.santosschein.app.presentation.admin.users.AdminUsersFragment;

import java.util.Locale;

/**
 * Abas da area administrativa (navegacao inferior).
 */
public enum AdminTab {
    DASHBOARD(R.id.admin_navigation_dashboard),
    ACCESS_LOGS(R.id.admin_navigation_access_logs),
    USERS(R.id.admin_navigation_users),
    ACCOUNT(R.id.admin_navigation_account);

    @IdRes
    private final int menuItemId;

    AdminTab(@IdRes int menuItemId) {
        this.menuItemId = menuItemId;
    }

    @IdRes
    public int getMenuItemId() {
        return menuItemId;
    }

    public String getTag() {
        return "admin_tab_" + name().toLowerCase(Locale.ROOT);
    }

    public Fragment createFragment() {
        switch (this) {
            case ACCESS_LOGS:
                return new AccessLogsFragment();
            case USERS:
                return new AdminUsersFragment();
            case ACCOUNT:
                return new AdminAccountFragment();
            case DASHBOARD:
            default:
                return new AdminDashboardFragment();
        }
    }

    public static AdminTab fromMenuItem(@IdRes int menuItemId) {
        for (AdminTab tab : values()) {
            if (tab.menuItemId == menuItemId) {
                return tab;
            }
        }
        return null;
    }
}
