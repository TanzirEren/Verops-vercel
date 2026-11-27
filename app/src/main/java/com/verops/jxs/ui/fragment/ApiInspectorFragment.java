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
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ApiInspectorFragment extends BaseVeropsFragment {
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

        binding.cardListNotice.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Clear Trace Buffer");
        binding.btnListNoticeAction.setOnClickListener(v -> {
            container.inspectorBuffer.clear();
            renderLogs();
        });

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(() -> {
            binding.swipeList.setRefreshing(false);
            renderLogs();
        });

        renderLogs();
    }

    private void renderLogs() {
        List<AppModels.ApiLogEntry> entries = container.inspectorBuffer.getEntries();
        binding.tvListNotice.setText("Live HTTP trace (tokens & Authorization headers automatically redacted).\n"
                + container.inspectorBuffer.getRateLimitSummary());

        if (entries.isEmpty()) {
            adapter.submitList(null);
            showEmptyState(binding.listStatePanel, "No API Requests Recorded Yet",
                    "Live requests to Vercel, GitHub, and Telegram APIs will appear here with latency and rate-limit headers.",
                    this::renderLogs);
            return;
        }
        hideStatePanel(binding.listStatePanel);
        List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            AppModels.ApiLogEntry e = entries.get(i);
            String badge = e.getStatusCode() >= 200 && e.getStatusCode() < 300 ? "READY" : "ERROR";
            String detail = e.getStatusCode() + " · " + e.getDurationMs() + "ms · Rate Remaining: " + e.getRateLimitRemaining();
            rows.add(new GenericRowAdapter.RowItem(
                    "req_" + i,
                    R.drawable.ic_terminal,
                    e.getMethod() + " " + e.getEndpoint(),
                    TimeFormatter.formatDateTime(e.getTimestamp()) + " · " + e.getSummary(),
                    badge,
                    detail,
                    "Copy Trace",
                    null,
                    null,
                    () -> ExternalLinkHelper.copyToClipboard(requireContext(), "API Trace",
                            e.getMethod() + " " + e.getEndpoint() + " -> " + detail),
                    null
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
