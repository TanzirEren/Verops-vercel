package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.verops.jxs.adapter.LogLineAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentLogsViewerBinding;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.DeploymentEvent;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.BuildErrorAnalyzer;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.LogRedactor;
import java.util.ArrayList;
import java.util.List;

public class ErrorInspectorFragment extends BaseVeropsFragment {
    private FragmentLogsViewerBinding binding;
    private LogLineAdapter adapter;
    private AppModels.BuildErrorDiagnosis lastDiagnosis;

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
        binding.chipLogErrors.setChecked(true);

        binding.btnLogsCopy.setOnClickListener(v ->
                ExternalLinkHelper.copyToClipboard(requireContext(), "Error Report", buildReportText()));
        binding.btnLogsShare.setOnClickListener(v ->
                ExternalLinkHelper.shareText(requireContext(), "VEROPS Diagnostic Error Report", buildReportText()));

        analyzeDeployment();
    }

    private void analyzeDeployment() {
        VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
        if (d == null || binding == null) return;
        binding.logsSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        container.ioExecutor.execute(() -> {
            ApiResult<List<DeploymentEvent>> res = container.deploymentRepository.fetchBuildLogs(d.getUid(), true);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.logsSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    showErrorState(binding.logsStatePanel, res, this::analyzeDeployment);
                    return;
                }
                List<DeploymentEvent> events = res.getData();
                lastDiagnosis = BuildErrorAnalyzer.analyze(events, d.getErrorMessage());

                binding.cardDiagnosis.setVisibility(View.VISIBLE);
                binding.tvDiagTitle.setText(lastDiagnosis.getTitle());
                binding.tvDiagExplanation.setText(lastDiagnosis.getExplanation());
                binding.tvDiagFix.setText("Recommended Fix: " + lastDiagnosis.getRecommendation());

                List<LogLineAdapter.LogLine> errorLines = new ArrayList<>();
                if (events != null) {
                    for (DeploymentEvent ev : events) {
                        if (ev.isErrorEvent()) {
                            errorLines.add(new LogLineAdapter.LogLine(ev.getCreated(), LogRedactor.redact(ev.getText()), true));
                        }
                    }
                }
                adapter.submitList(errorLines);
            });
        });
    }

    private String buildReportText() {
        VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
        StringBuilder sb = new StringBuilder();
        sb.append("VEROPS Diagnostic Summary\n");
        if (d != null) {
            sb.append("Deployment: ").append(d.getName()).append(" (").append(d.getUid()).append(")\n");
            sb.append("State: ").append(d.getReadyState()).append("\n");
        }
        if (lastDiagnosis != null) {
            sb.append("Diagnosis: ").append(lastDiagnosis.getTitle()).append("\n");
            sb.append("Cause: ").append(lastDiagnosis.getExplanation()).append("\n");
            sb.append("Recommendation: ").append(lastDiagnosis.getRecommendation()).append("\n\n");
        }
        sb.append(adapter.dumpAllText());
        return LogRedactor.redact(sb.toString());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
