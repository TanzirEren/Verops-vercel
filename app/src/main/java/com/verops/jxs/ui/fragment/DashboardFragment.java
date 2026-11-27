package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.verops.jxs.R;
import com.verops.jxs.adapter.DeploymentAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentDashboardBinding;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import java.util.List;

public class DashboardFragment extends BaseVeropsFragment {
    private FragmentDashboardBinding binding;
    private DeploymentAdapter deploymentAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        deploymentAdapter = new DeploymentAdapter(deployment -> {
            sessionVm.setSelectedDeployment(deployment);
            navigateTo(R.id.nav_deployment_detail);
        });
        binding.rvDashDeployments.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDashDeployments.setAdapter(deploymentAdapter);

        binding.swipeDashboard.setOnRefreshListener(this::loadDashboard);
        binding.btnDashSwitchTeam.setOnClickListener(v -> navigateTo(R.id.nav_teams));
        binding.btnQaGithub.setOnClickListener(v -> navigateTo(R.id.nav_github_import));
        binding.btnQaZip.setOnClickListener(v -> navigateTo(R.id.nav_zip_deploy));
        binding.btnQaFolder.setOnClickListener(v -> navigateTo(R.id.nav_mobile_deploy));
        binding.btnQaTelegram.setOnClickListener(v -> navigateTo(R.id.nav_telegram_wizard));
        binding.btnQaAccounts.setOnClickListener(v -> navigateTo(R.id.nav_accounts));
        binding.btnQaInspector.setOnClickListener(v -> navigateTo(R.id.nav_api_inspector));

        sessionVm.getActiveAccount().observe(getViewLifecycleOwner(), this::bindAccountHeader);
        sessionVm.getSessionGeneration().observe(getViewLifecycleOwner(), gen -> loadDashboard());
    }

    private void bindAccountHeader(VercelAccount acc) {
        if (binding == null) return;
        if (acc == null) {
            binding.tvDashAccountName.setText("No Account Connected");
            binding.tvDashTeamScope.setText("Tap Accounts to connect");
            return;
        }
        binding.tvDashAccountName.setText(acc.getLabel() + " (@" + acc.getUsername() + ")");
        binding.tvDashTeamScope.setText("Scope: " + acc.getDisplayScope());
        binding.tvDashConnectionMeta.setText((acc.isDemo() ? "DEMO MODE" : "KEYSTORE AES-GCM")
                + " · " + container.inspectorBuffer.getRateLimitSummary());
    }

    private void loadDashboard() {
        if (binding == null) return;
        binding.dashSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.dashStatePanel);

        container.ioExecutor.execute(() -> {
            ApiResult<List<VercelProject>> projRes = container.projectRepository.fetchProjects(null, false);
            ApiResult<List<VercelDeployment>> depRes = container.deploymentRepository.fetchDeployments(null, null, null, false);

            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeDashboard.setRefreshing(false);
                binding.dashSkeleton.skeletonContainer.setVisibility(View.GONE);
                binding.tvStatRatelimit.setText(container.inspectorBuffer.getRateLimitSummary());

                if (projRes.isSuccess() && projRes.getData() != null) {
                    binding.tvStatProjects.setText(String.valueOf(projRes.getData().size()));
                } else {
                    binding.tvStatProjects.setText("—");
                }

                if (!depRes.isSuccess()) {
                    deploymentAdapter.submitList(null);
                    showErrorState(binding.dashStatePanel, depRes, this::loadDashboard);
                    return;
                }

                List<VercelDeployment> deps = depRes.getData();
                int ready = 0;
                int issues = 0;
                if (deps != null) {
                    for (VercelDeployment d : deps) {
                        if ("READY".equalsIgnoreCase(d.getReadyState())) ready++;
                        else if ("ERROR".equalsIgnoreCase(d.getReadyState())
                                || "BUILDING".equalsIgnoreCase(d.getReadyState())
                                || "QUEUED".equalsIgnoreCase(d.getReadyState())) issues++;
                    }
                }
                binding.tvStatReady.setText(String.valueOf(ready));
                binding.tvStatIssues.setText(String.valueOf(issues));

                if (deps == null || deps.isEmpty()) {
                    deploymentAdapter.submitList(null);
                    showEmptyState(binding.dashStatePanel, "No Deployments Yet",
                            "Import a GitHub repository or upload a local ZIP/folder to launch your first deployment.",
                            this::loadDashboard);
                } else {
                    List<VercelDeployment> top = deps.size() > 6 ? deps.subList(0, 6) : deps;
                    deploymentAdapter.submitList(top);
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
