package com.santosschein.app.presentation.admin.accesslogs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.santosschein.app.R;
import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.presentation.admin.AdminFormatters;

import java.util.ArrayList;
import java.util.List;

/**
 * Lista do historico com rodape de paginacao (carregando, erro ou fim da lista).
 */
public final class AccessLogAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface Listener {
        void onAccessClick(AccessLog log);

        void onRetryLoadMore();
    }

    private static final int TYPE_ITEM = 0;
    private static final int TYPE_FOOTER = 1;

    private final Listener listener;
    private final List<AccessLog> items = new ArrayList<>();
    private AccessLogListModel model;

    public AccessLogAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(AccessLogListModel newModel) {
        List<AccessLog> newItems = newModel == null ? new ArrayList<>() : newModel.getItems();
        boolean appended = model != null
                && !items.isEmpty()
                && newItems.size() >= items.size()
                && newItems.subList(0, items.size()).equals(items);
        int previousSize = items.size();
        model = newModel;
        items.clear();
        items.addAll(newItems);

        if (appended) {
            notifyItemRangeInserted(previousSize, items.size() - previousSize);
            notifyItemChanged(items.size());
        } else {
            notifyDataSetChanged();
        }
    }

    @Override
    public int getItemViewType(int position) {
        return position < items.size() ? TYPE_ITEM : TYPE_FOOTER;
    }

    @Override
    public int getItemCount() {
        return items.isEmpty() ? 0 : items.size() + 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_FOOTER) {
            return new FooterViewHolder(inflater.inflate(R.layout.item_admin_list_footer, parent, false));
        }
        return new ItemViewHolder(inflater.inflate(R.layout.item_admin_access_log, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof ItemViewHolder) {
            AccessLog log = items.get(position);
            AccessLogViewBinder.bind(holder.itemView, log);
            holder.itemView.setOnClickListener(view -> listener.onAccessClick(log));
        } else {
            ((FooterViewHolder) holder).bind(model, listener);
        }
    }

    static final class ItemViewHolder extends RecyclerView.ViewHolder {
        ItemViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

    static final class FooterViewHolder extends RecyclerView.ViewHolder {

        private final View progress;
        private final TextView message;
        private final View retryButton;

        FooterViewHolder(@NonNull View itemView) {
            super(itemView);
            progress = itemView.findViewById(R.id.footerProgress);
            message = itemView.findViewById(R.id.footerMessage);
            retryButton = itemView.findViewById(R.id.footerRetryButton);
        }

        void bind(AccessLogListModel model, Listener listener) {
            boolean failed = model != null && model.getLoadMoreError() != null;
            boolean loading = model != null && !failed && model.isHasMore();
            progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            retryButton.setVisibility(failed ? View.VISIBLE : View.GONE);
            retryButton.setOnClickListener(view -> listener.onRetryLoadMore());

            if (failed) {
                message.setVisibility(View.VISIBLE);
                message.setText(R.string.admin_load_more_error);
            } else if (loading) {
                message.setVisibility(View.GONE);
            } else {
                message.setVisibility(View.VISIBLE);
                long total = model == null ? 0 : model.getTotalElements();
                message.setText(itemView.getContext().getString(R.string.admin_list_end)
                        + " · " + AdminFormatters.count(total, "acesso", "acessos"));
            }
        }
    }
}
