package com.santosschein.app.presentation.admin.accesslogs;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.santosschein.app.R;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.presentation.admin.AdminFormatters;
import com.santosschein.app.presentation.admin.AdminViews;

/**
 * Preenche o cartao de um acesso (item_admin_access_log), usado no historico e no painel.
 */
public final class AccessLogViewBinder {

    private AccessLogViewBinder() {
    }

    public static void bind(View itemView, AccessLog log) {
        Context context = itemView.getContext();
        TextView avatar = itemView.findViewById(R.id.accessAvatar);
        TextView userName = itemView.findViewById(R.id.accessUserName);
        TextView device = itemView.findViewById(R.id.accessDevice);
        TextView status = itemView.findViewById(R.id.accessStatus);
        TextView loginTime = itemView.findViewById(R.id.accessLoginTime);
        TextView loginDate = itemView.findViewById(R.id.accessLoginDate);
        TextView logoutTime = itemView.findViewById(R.id.accessLogoutTime);
        TextView logoutDate = itemView.findViewById(R.id.accessLogoutDate);

        AdminViews.bindAvatar(avatar, log.getUserName());
        userName.setText(log.getUserName());
        device.setText(log.getDevice() != null ? log.getDevice() : context.getString(R.string.admin_no_device));
        AdminViews.bindStatus(status, log.getStatus());

        loginTime.setText(AdminFormatters.time(log.getLoginAt()));
        loginDate.setText(AdminFormatters.date(log.getLoginAt()));
        // Sem logout confirmado, a coluna de saida mostra um traco (Parte 3 do relatorio).
        logoutTime.setText(AdminFormatters.time(log.getLogoutAt()));
        logoutDate.setText(log.getLogoutAt() == null
                ? context.getString(R.string.admin_details_logout_missing)
                : AdminFormatters.date(log.getLogoutAt()));

        itemView.setContentDescription(log.getUserName()
                + ", " + AdminFormatters.statusLabel(log.getStatus())
                + ". " + context.getString(R.string.admin_login_label) + " " + AdminFormatters.dateTime(log.getLoginAt())
                + ". " + context.getString(R.string.admin_logout_label) + " "
                + (log.getLogoutAt() == null
                ? context.getString(R.string.admin_details_logout_missing)
                : AdminFormatters.dateTime(log.getLogoutAt())));
    }
}
