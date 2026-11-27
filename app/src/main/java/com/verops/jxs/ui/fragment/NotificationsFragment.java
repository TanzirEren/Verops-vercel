package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.verops.jxs.R;
import com.verops.jxs.adapter.GenericRowAdapter;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class NotificationsFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private GenericRowAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentListScreenBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        container.notificationStorage.markAllRead();

        binding.cardListNotice.setVisibility(View.VISIBLE);
        binding.tvListNotice.setText("Deployment triggers, promotions, rollbacks, account events, and Telegram webhook alerts.");
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Clear Notifications");
        binding.btnListNoticeAction.setOnClickListener(v -> confirmDestructive(
                "Clear Notifications",
                "Clear all stored operational notifications on this device?",
                "Clear",
                () -> {
                    container.notificationStorage.clear();
                    render();
                }
        ));

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(() -> {
            binding.swipeList.setRefreshing(false);
            render();
        });

        render();
    }

    private void render() {
        List<AppModels.AppNotification> items = container.notificationStorage.getAll();
        if (items.isEmpty()) {
            adapter.submitList(null);
            showEmptyState(binding.listStatePanel, "Notifications Cleared",
                    "Operational events from deployments, accounts, and bots will appear here.", this::render);
            return;
        }
        hideStatePanel(binding.listStatePanel);
        List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
        for (AppModels.AppNotification n : items) {
            int icon = "ERROR".equals(n.getSeverity()) ? R.drawable.ic_error
                    : ("WARNING".equals(n.getSeverity()) ? R.drawable.ic_warning : R.drawable.ic_notifications);
            rows.add(new GenericRowAdapter.RowItem(
                    n.getId(),
                    icon,
                    n.getTitle(),
                    n.getMessage(),
                    n.getSeverity(),
                    TimeFormatter.relativeTime(n.getTimestamp()),
                    null, null, null, null, null
            ));
        }
        adapter.submitList(rows);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
