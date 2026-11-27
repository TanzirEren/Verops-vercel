package com.verops.jxs.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.verops.jxs.databinding.ItemGenericRowBinding;
import com.verops.jxs.utility.GlassStyleHelper;
import java.util.ArrayList;
import java.util.List;

public class GenericRowAdapter extends RecyclerView.Adapter<GenericRowAdapter.Holder> {

    public static class RowItem {
        public final String id;
        public final @DrawableRes int iconRes;
        public final String title;
        public final String subtitle;
        public final String badge;
        public final String detail;
        public final String primaryBtnLabel;
        public final String secondaryBtnLabel;
        public final Runnable onCardClick;
        public final Runnable onPrimaryClick;
        public final Runnable onSecondaryClick;

        public RowItem(String id, int iconRes, String title, String subtitle, String badge, String detail,
                       String primaryBtnLabel, String secondaryBtnLabel,
                       Runnable onCardClick, Runnable onPrimaryClick, Runnable onSecondaryClick) {
            this.id = id;
            this.iconRes = iconRes;
            this.title = title;
            this.subtitle = subtitle;
            this.badge = badge;
            this.detail = detail;
            this.primaryBtnLabel = primaryBtnLabel;
            this.secondaryBtnLabel = secondaryBtnLabel;
            this.onCardClick = onCardClick;
            this.onPrimaryClick = onPrimaryClick;
            this.onSecondaryClick = onSecondaryClick;
        }
    }

    private final List<RowItem> items = new ArrayList<>();

    public void submitList(List<RowItem> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemGenericRowBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        RowItem item = items.get(position);
        h.b.ivRowIcon.setImageResource(item.iconRes);
        h.b.tvRowTitle.setText(item.title);
        h.b.tvRowSubtitle.setText(item.subtitle != null ? item.subtitle : "");

        if (item.badge != null && !item.badge.isEmpty()) {
            h.b.tvRowBadge.setVisibility(View.VISIBLE);
            GlassStyleHelper.styleDeploymentStateBadge(h.b.tvRowBadge, item.badge);
        } else {
            h.b.tvRowBadge.setVisibility(View.GONE);
        }

        if (item.detail != null && !item.detail.isEmpty()) {
            h.b.tvRowDetail.setVisibility(View.VISIBLE);
            h.b.tvRowDetail.setText(item.detail);
        } else {
            h.b.tvRowDetail.setVisibility(View.GONE);
        }

        boolean hasPrimary = item.primaryBtnLabel != null && item.onPrimaryClick != null;
        boolean hasSecondary = item.secondaryBtnLabel != null && item.onSecondaryClick != null;
        if (hasPrimary || hasSecondary) {
            h.b.rowActionsContainer.setVisibility(View.VISIBLE);
            if (hasPrimary) {
                h.b.btnRowPrimary.setVisibility(View.VISIBLE);
                h.b.btnRowPrimary.setText(item.primaryBtnLabel);
                h.b.btnRowPrimary.setOnClickListener(v -> item.onPrimaryClick.run());
            } else {
                h.b.btnRowPrimary.setVisibility(View.GONE);
            }
            if (hasSecondary) {
                h.b.btnRowSecondary.setVisibility(View.VISIBLE);
                h.b.btnRowSecondary.setText(item.secondaryBtnLabel);
                h.b.btnRowSecondary.setOnClickListener(v -> item.onSecondaryClick.run());
            } else {
                h.b.btnRowSecondary.setVisibility(View.GONE);
            }
        } else {
            h.b.rowActionsContainer.setVisibility(View.GONE);
        }

        if (item.onCardClick != null) {
            h.b.getRoot().setOnClickListener(v -> item.onCardClick.run());
        } else {
            h.b.getRoot().setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemGenericRowBinding b;
        Holder(ItemGenericRowBinding b) { super(b.getRoot()); this.b = b; }
    }
}
