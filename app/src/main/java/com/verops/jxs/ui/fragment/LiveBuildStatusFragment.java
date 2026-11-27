package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.verops.jxs.R;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentLiveBuildBinding;
import com.verops.jxs.model.DeploymentEvent;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.GlassStyleHelper;
import java.util.List;

public class LiveBuildStatusFragment extends BaseVeropsFragment {
    private FragmentLiveBuildBinding binding;
    private boolean polling = false;
    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (!polling || !isAdded()) return;
            refreshOnce();
            container.mainHandler.postDelayed(this, 3500L);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentLiveBuildBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnLiveLogs.setOnClickListener(v -> navigateTo(R.id.nav_build_logs));
        binding.btnLiveCancel.setOnClickListener(v -> {
            VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
            if (d == null) return;
            confirmDestructive("Cancel Build", "Cancel deployment " + d.getUid() + "?", "Cancel", () ->
                    container.ioExecutor.execute(() -> {
                        ApiResult<VercelDeployment> res = container.deploymentRepository.cancelDeployment(d.getUid());
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                sessionVm.setSelectedDeployment(res.getData());
                                updateUi(res.getData(), null);
                            } else {
                                showToast(res.getErrorMessage());
                            }
                        });
                    }));
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        polling = true;
        container.mainHandler.post(pollTask);
    }

    @Override
    public void onPause() {
        super.onPause();
        polling = false;
        container.mainHandler.removeCallbacks(pollTask);
    }

    private void refreshOnce() {
        VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
        if (d == null) return;
        container.ioExecutor.execute(() -> {
            ApiResult<VercelDeployment> det = container.deploymentRepository.fetchDeploymentDetail(d.getUid());
            ApiResult<List<DeploymentEvent>> evs = container.deploymentRepository.fetchBuildLogs(d.getUid(), false);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                if (det.isSuccess() && det.getData() != null) {
                    sessionVm.setSelectedDeployment(det.getData());
                    updateUi(det.getData(), evs.isSuccess() ? evs.getData() : null);
                    if (det.getData().isTerminalState()) {
                        polling = false;
                        container.mainHandler.removeCallbacks(pollTask);
                    }
                }
            });
        });
    }

    private void updateUi(VercelDeployment d, @Nullable List<DeploymentEvent> events) {
        binding.tvLiveTitle.setText(d.getName() != null ? d.getName() : d.getUid());
        String state = d.getReadyState().toUpperCase();
        GlassStyleHelper.styleDeploymentStateBadge(binding.tvLiveBadge, state);
        binding.btnLiveCancel.setEnabled(!d.isTerminalState());

        int progress = 20;
        if ("BUILDING".equals(state)) progress = 55;
        else if ("INITIALIZING".equals(state)) progress = 35;
        else if (d.isTerminalState()) progress = 100;
        binding.pbLiveBuild.setProgress(progress);

        StringBuilder sb = new StringBuilder();
        sb.append("[1] Queued & Initialized ✓\n");
        sb.append("[2] Building & Bundling ").append("QUEUED".equals(state) ? "…" : "✓").append("\n");
        sb.append("[3] Finalizing: ").append(state).append("\n\n");
        if (events != null && !events.isEmpty()) {
            int start = Math.max(0, events.size() - 6);
            for (int i = start; i < events.size(); i++) {
                sb.append("> ").append(events.get(i).getText()).append("\n");
            }
        }
        binding.tvLiveSteps.setText(sb.toString());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
