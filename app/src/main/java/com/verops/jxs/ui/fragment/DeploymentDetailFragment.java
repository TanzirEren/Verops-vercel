package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.verops.jxs.R;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentDeploymentDetailBinding;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.GlassStyleHelper;
import com.verops.jxs.utility.TimeFormatter;

public class DeploymentDetailFragment extends BaseVeropsFragment {
    private FragmentDeploymentDetailBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentDeploymentDetailBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionVm.getSelectedDeployment().observe(getViewLifecycleOwner(), this::bindDeployment);

        binding.btnDdLiveStatus.setOnClickListener(v -> navigateTo(R.id.nav_live_build));
        binding.btnDdBuildLogs.setOnClickListener(v -> navigateTo(R.id.nav_build_logs));
        binding.btnDdRuntimeLogs.setOnClickListener(v -> navigateTo(R.id.nav_runtime_logs));
        binding.btnDdErrorInspector.setOnClickListener(v -> navigateTo(R.id.nav_error_inspector));
        binding.btnDdCompare.setOnClickListener(v -> {
            VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
            if (d != null) sessionVm.setSelectedCompareDeploymentA(d.getUid());
            navigateTo(R.id.nav_compare_deployments);
        });
        binding.btnDdRedeploy.setOnClickListener(v -> navigateTo(R.id.nav_redeploy));
        binding.btnDdRollback.setOnClickListener(v -> navigateTo(R.id.nav_rollback));
        binding.btnDdPromote.setOnClickListener(v -> confirmPromote());
        binding.btnDdCancel.setOnClickListener(v -> confirmCancel());
    }

    private void bindDeployment(VercelDeployment d) {
        if (d == null || binding == null) return;
        binding.tvDdName.setText(d.getName() != null ? d.getName() : d.getUid());
        GlassStyleHelper.styleDeploymentStateBadge(binding.tvDdState, d.getReadyState());
        binding.tvDdUrl.setText(d.getHttpsUrl());

        String branch = d.getGitBranch() != null ? d.getGitBranch() : "manual";
        String sha = d.getCommitSha() != null ? d.getCommitSha().substring(0, Math.min(7, d.getCommitSha().length())) : "—";
        String msg = d.getCommitMessage() != null ? d.getCommitMessage() : "Direct upload";
        String region = (d.getRegions() != null && !d.getRegions().isEmpty()) ? String.join(", ", d.getRegions()) : "auto";
        String duration = TimeFormatter.formatDurationMs(d.getBuildingAt(), d.getReadyAt());

        StringBuilder meta = new StringBuilder();
        meta.append("ID: ").append(d.getUid()).append("\n")
                .append("Target: ").append(d.getTarget() != null ? d.getTarget() : "preview").append("\n")
                .append("Branch: ").append(branch).append(" (").append(sha).append(")\n")
                .append("Commit: ").append(msg).append("\n")
                .append("Regions: ").append(region).append(" · Build Time: ").append(duration).append("\n")
                .append("Created: ").append(TimeFormatter.formatDateTime(d.getCreatedAt()));
        if (d.getErrorMessage() != null && !d.getErrorMessage().isEmpty()) {
            meta.append("\nError: ").append(d.getErrorMessage());
        }
        binding.tvDdMetadata.setText(meta.toString());

        binding.btnDdCancel.setEnabled(!d.isTerminalState());
        binding.btnDdPromote.setEnabled("READY".equalsIgnoreCase(d.getReadyState()));

        binding.btnDdOpenUrl.setOnClickListener(v -> ExternalLinkHelper.openUrl(requireContext(), d.getHttpsUrl()));
        binding.btnDdInspectorWeb.setOnClickListener(v -> {
            String url = d.getInspectorUrl() != null && !d.getInspectorUrl().isEmpty()
                    ? d.getInspectorUrl() : "https://vercel.com/deployments";
            ExternalLinkHelper.openUrl(requireContext(), url);
        });
    }

    private void confirmPromote() {
        VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
        if (d == null) return;
        confirmDestructive("Promote to Production",
                "Promote deployment " + d.getUid() + " to live Production traffic?",
                "Promote",
                () -> container.ioExecutor.execute(() -> {
                    ApiResult<Void> res = container.deploymentRepository.promoteDeployment(d.getProjectId(), d.getUid());
                    container.mainHandler.post(() -> {
                        if (!isAdded()) return;
                        showToast(res.isSuccess() ? "Promoted to Production." : res.getErrorMessage());
                    });
                }));
    }

    private void confirmCancel() {
        VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
        if (d == null) return;
        confirmDestructive("Cancel Deployment",
                "Cancel running build " + d.getUid() + "?",
                "Cancel Build",
                () -> container.ioExecutor.execute(() -> {
                    ApiResult<VercelDeployment> res = container.deploymentRepository.cancelDeployment(d.getUid());
                    container.mainHandler.post(() -> {
                        if (!isAdded()) return;
                        if (res.isSuccess()) {
                            sessionVm.setSelectedDeployment(res.getData());
                            showToast("Deployment canceled.");
                        } else {
                            showToast(res.getErrorMessage());
                        }
                    });
                }));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
