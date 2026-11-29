package com.santosschein.app.presentation.admin.users;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.santosschein.app.R;
import com.santosschein.app.domain.model.AdminUser;
import com.santosschein.app.presentation.admin.AdminViews;

import java.util.ArrayList;
import java.util.List;

/**
 * Contas cadastradas (lista de usuarios e filtro de usuario do historico).
 */
public final class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.ViewHolder> {

    public interface Listener {
        void onUserClick(AdminUser user);
    }

    private final Listener listener;
    private final List<AdminUser> users = new ArrayList<>();
    private String selectedUserId;

    public AdminUserAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<AdminUser> newUsers) {
        users.clear();
        if (newUsers != null) {
            users.addAll(newUsers);
        }
        notifyDataSetChanged();
    }

    /**
     * Destaca a conta escolhida no filtro de usuario (nulo = nenhuma).
     */
    public void setSelectedUserId(String userId) {
        selectedUserId = userId;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_user, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AdminUser user = users.get(position);
        holder.bind(user, user.getId() != null && user.getId().equals(selectedUserId));
        holder.itemView.setOnClickListener(view -> listener.onUserClick(user));
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView avatar;
        private final TextView name;
        private final TextView email;
        private final TextView roleBadge;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.userAvatar);
            name = itemView.findViewById(R.id.userName);
            email = itemView.findViewById(R.id.userEmail);
            roleBadge = itemView.findViewById(R.id.userRoleBadge);
        }

        void bind(AdminUser user, boolean selected) {
            AdminViews.bindAvatar(avatar, user.getName());
            name.setText(user.getName());
            email.setText(user.getEmail());
            if (user.isAdmin()) {
                roleBadge.setText(R.string.admin_role_admin);
                AdminViews.tint(roleBadge, R.color.admin_primary_container, R.color.admin_on_primary_container);
            } else {
                roleBadge.setText(R.string.admin_role_client);
                AdminViews.tint(roleBadge, R.color.admin_card_alt, R.color.admin_on_surface_variant);
            }
            if (itemView instanceof MaterialCardView) {
                MaterialCardView card = (MaterialCardView) itemView;
                card.setStrokeColor(itemView.getContext().getColor(
                        selected ? R.color.admin_primary : R.color.admin_outline_variant));
                card.setStrokeWidth(itemView.getResources().getDimensionPixelSize(
                        selected ? R.dimen.admin_selected_stroke : R.dimen.admin_card_stroke));
            }
            itemView.setContentDescription(user.getName() + ", " + user.getEmail() + ", "
                    + itemView.getContext().getString(user.isAdmin() ? R.string.admin_role_admin : R.string.admin_role_client));
        }
    }
}
