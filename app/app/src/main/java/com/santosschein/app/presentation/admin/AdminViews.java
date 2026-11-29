package com.santosschein.app.presentation.admin;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.santosschein.app.R;
import com.santosschein.app.domain.model.AccessLogStatus;

/**
 * Aparencia compartilhada pelas telas administrativas: etiqueta de situacao e avatar com iniciais.
 */
public final class AdminViews {

    private static final int[][] AVATAR_COLORS = {
            {R.color.admin_avatar_1_bg, R.color.admin_avatar_1_fg},
            {R.color.admin_avatar_2_bg, R.color.admin_avatar_2_fg},
            {R.color.admin_avatar_3_bg, R.color.admin_avatar_3_fg},
            {R.color.admin_avatar_4_bg, R.color.admin_avatar_4_fg},
            {R.color.admin_avatar_5_bg, R.color.admin_avatar_5_fg},
    };

    private AdminViews() {
    }

    @ColorRes
    public static int statusBackground(AccessLogStatus status) {
        if (status == AccessLogStatus.EM_ABERTO) {
            return R.color.admin_status_open_bg;
        }
        if (status == AccessLogStatus.LOGOUT) {
            return R.color.admin_status_logout_bg;
        }
        return R.color.admin_status_expired_bg;
    }

    @ColorRes
    public static int statusForeground(AccessLogStatus status) {
        if (status == AccessLogStatus.EM_ABERTO) {
            return R.color.admin_status_open_fg;
        }
        if (status == AccessLogStatus.LOGOUT) {
            return R.color.admin_status_logout_fg;
        }
        return R.color.admin_status_expired_fg;
    }

    @DrawableRes
    public static int statusIcon(AccessLogStatus status) {
        if (status == AccessLogStatus.EM_ABERTO) {
            return R.drawable.ic_admin_schedule;
        }
        if (status == AccessLogStatus.LOGOUT) {
            return R.drawable.ic_admin_check_circle;
        }
        return R.drawable.ic_admin_hourglass;
    }

    /**
     * Etiqueta colorida da situacao: azul (em aberto), verde (saida confirmada), ambar (expirada).
     */
    public static void bindStatus(TextView pill, AccessLogStatus status) {
        pill.setText(AdminFormatters.statusLabel(status));
        tint(pill, statusBackground(status), statusForeground(status));
    }

    /**
     * Fundo e texto de uma etiqueta ou avatar (o icone a esquerda acompanha a cor do texto).
     */
    public static void tint(TextView view, @ColorRes int background, @ColorRes int foreground) {
        ColorStateList foregroundColor = ContextCompat.getColorStateList(view.getContext(), foreground);
        view.setBackgroundTintList(ContextCompat.getColorStateList(view.getContext(), background));
        view.setTextColor(foregroundColor);
        TextViewCompat.setCompoundDrawableTintList(view, foregroundColor);
    }

    /**
     * Bolha com o icone da situacao (cartoes do painel).
     */
    public static void bindStatusIcon(ImageView icon, AccessLogStatus status) {
        icon.setImageResource(statusIcon(status));
        icon.setBackgroundTintList(ContextCompat.getColorStateList(icon.getContext(), statusBackground(status)));
        icon.setImageTintList(ContextCompat.getColorStateList(icon.getContext(), statusForeground(status)));
    }

    /**
     * Avatar com as iniciais; a cor depende do nome, para a mesma pessoa manter a mesma cor.
     */
    public static void bindAvatar(TextView avatar, String name) {
        avatar.setText(AdminFormatters.initials(name));
        int index = name == null ? 0 : Math.abs(AdminFormatters.searchKey(name).hashCode() % AVATAR_COLORS.length);
        tint(avatar, AVATAR_COLORS[index][0], AVATAR_COLORS[index][1]);
    }

    /**
     * Recorta o conteudo no contorno arredondado do fundo (barra do painel e cartoes em gradiente).
     */
    public static void clipToRoundedBackground(View view) {
        view.setClipToOutline(true);
    }
}
