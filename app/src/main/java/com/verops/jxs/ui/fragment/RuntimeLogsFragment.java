package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.verops.jxs.adapter.LogLineAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentLogsViewerBinding;
import com.verops.jxs.model.RuntimeLogEntry;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.LogRedactor;
import java.util.ArrayList;
import java.util.List;

public class RuntimeLogsFragment extends BaseVeropsFragment {
    private FragmentLogsViewerBinding binding;
    private LogLineAdapter adapter;
    private final List<LogLineAdapter.LogLine> allLines = new ArrayList<>();
    private boolean errorsOnly = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentLogsViewerBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adapter = new LogLineAdapter();
        binding.rvLogs.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLogs.setAdapter(adapter);

        binding.chipLogAll.setOnClickListener(v -> { errorsOnly = false; applyFilter(); });
        binding.chipLogErrors.setOnClickListener(v -> { errorsOnly = true; applyFilter(); });
        binding.etLogSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilter(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnLogsCopy.setOnClickListener(v ->
                ExternalLinkHelper.copyToClipboard(requireContext(), "Runtime Logs", LogRedactor.redact(adapter.dumpAllText())));
        binding.btnLogsShare.setOnClickListener(v ->
                ExternalLinkHelper.shareText(requireContext(), "VEROPS Redacted Runtime Logs", adapter.dumpAllText()));

        loadRuntimeLogs();
    }

    private void loadRuntimeLogs() {
        VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
        if (d == null || binding == null) return;
        binding.logsSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.logsStatePanel);

        container.ioExecutor.execute(() -> {
            String projId = d.getProjectId() != null ? d.getProjectId() : d.getName();
            ApiResult<List<RuntimeLogEntry>> res = container.deploymentRepository.fetchRuntimeLogs(projId, d.getUid());
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.logsSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    showErrorState(binding.logsStatePanel, res, this::loadRuntimeLogs);
                    return;
                }
                allLines.clear();
                if (res.getData() != null) {
                    for (RuntimeLogEntry r : res.getData()) {
                        boolean isErr = "error".equalsIgnoreCase(r.getLevel()) || r.getResponseStatusCode() >= 500;
                        String text = (r.getRequestMethod() != null ? r.getRequestMethod() + " " : "")
                                + (r.getRequestPath() != null ? r.getRequestPath() + " " : "")
                                + (r.getResponseStatusCode() > 0 ? "[" + r.getResponseStatusCode() + "] " : "")
                                + LogRedactor.redact(r.getMessage());
                        allLines.add(new LogLineAdapter.LogLine(r.getTimestampInMs(), text, isErr));
                    }
                }
                applyFilter();
            });
        });
    }

    private void applyFilter() {
        String q = binding.etLogSearch.getText() != null ? binding.etLogSearch.getText().toString().trim().toLowerCase() : "";
        List<LogLineAdapter.LogLine> filtered = new ArrayList<>();
        for (LogLineAdapter.LogLine l : allLines) {
            if (errorsOnly && !l.isError) continue;
            if (!q.isEmpty() && !l.text.toLowerCase().contains(q)) continue;
            filtered.add(l);
        }
        adapter.submitList(filtered);
        if (filtered.isEmpty()) {
            showEmptyState(binding.logsStatePanel, "No Runtime Logs Available",
                    "No recent serverless invocations matched, or runtime log streaming requires a higher Vercel plan/scope.",
                    this::loadRuntimeLogs);
        } else {
            hideStatePanel(binding.logsStatePanel);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
