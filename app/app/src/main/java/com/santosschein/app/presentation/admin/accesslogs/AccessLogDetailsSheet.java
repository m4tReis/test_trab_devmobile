package com.santosschein.app.presentation.admin.accesslogs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.santosschein.app.R;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.admin.AdminViews;

/**
 * Detalhes de um acesso: aparelho, entrada, saida, validade e encerramento da sessao.
 */
public final class AccessLogDetailsSheet extends BottomSheetDialogFragment {

    public static final String TAG = "admin_access_details";
    private static final String ARG_ACCESS_LOG = "access_log";

    public static AccessLogDetailsSheet newInstance(AccessLog log) {
        Bundle arguments = new Bundle();
        arguments.putSerializable(ARG_ACCESS_LOG, log);
        AccessLogDetailsSheet sheet = new AccessLogDetailsSheet();
        sheet.setArguments(arguments);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.sheet_admin_access_details, container, false);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AccessLog log = getArguments() == null ? null : (AccessLog) getArguments().getSerializable(ARG_ACCESS_LOG);
        if (log == null) {
            dismissAllowingStateLoss();
            return;
        }

        AdminViews.bindAvatar(view.findViewById(R.id.detailsAvatar), log.getUserName());
        ((TextView) view.findViewById(R.id.detailsUserName)).setText(log.getUserName());
        AdminViews.bindStatus(view.findViewById(R.id.detailsStatus), log.getStatus());

        LinearLayout rows = view.findViewById(R.id.detailsRows);
        addRow(rows, R.drawable.ic_admin_smartphone, R.string.admin_details_device,
                log.getDevice() != null ? log.getDevice() : getString(R.string.admin_no_device));
        addRow(rows, R.drawable.ic_admin_login, R.string.admin_details_login, AdminFormatters.dateTime(log.getLoginAt()));
        addRow(rows, R.drawable.ic_admin_logout, R.string.admin_details_logout, log.getLogoutAt() == null
                ? AdminFormatters.DASH + "  " + getString(R.string.admin_details_logout_missing)
                : AdminFormatters.dateTime(log.getLogoutAt()));
        addRow(rows, R.drawable.ic_admin_timer, R.string.admin_details_expires, AdminFormatters.dateTime(log.getExpiresAt()));
        addRow(rows, R.drawable.ic_admin_lock, R.string.admin_details_closed, closedText(log));
    }

    private String closedText(AccessLog log) {
        if (log.getClosedAt() == null || log.getStatus() == AccessLogStatus.EM_ABERTO) {
            return getString(R.string.admin_details_closed_open);
        }
        String when = AdminFormatters.dateTime(log.getClosedAt());
        return log.getStatus() == AccessLogStatus.LOGOUT
                ? getString(R.string.admin_details_closed_logout, when)
                : getString(R.string.admin_details_closed_expired, when);
    }

    private void addRow(LinearLayout rows, @DrawableRes int icon, @StringRes int label, String value) {
        View row = getLayoutInflater().inflate(R.layout.item_admin_detail_row, rows, false);
        ((ImageView) row.findViewById(R.id.detailIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.detailLabel)).setText(label);
        ((TextView) row.findViewById(R.id.detailValue)).setText(value);
        rows.addView(row);
    }
}
