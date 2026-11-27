package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.chip.Chip;
import com.verops.jxs.R;
import com.verops.jxs.adapter.DeploymentAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import java.util.Arrays;
import java.util.List;

public class DeploymentHistoryFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private DeploymentAdapter adapter;
    private String stateFilter = "";
    private String projectIdFilter = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentListScreenBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            projectIdFilter = getArguments().getString("projectId", null);
        }

        binding.hsvFilterChips.setVisibility(View.VISIBLE);
        for (String st : Arrays.asList("ALL", "READY", "BUILDING", "ERROR", "CANCELED")) {
            Chip chip = new Chip(requireContext());
            chip.setText(st);
            chip.setCheckable(true);
            chip.setChecked("ALL".equals(st));
            chip.setOnClickListener(v -> {
                stateFilter = "ALL".equals(st) ? "" : st;
                loadDeployments();
            });
            binding.chipGroupFilters.addView(chip);
        }

        if (projectIdFilter != null) {
            VercelProject proj = sessionVm.getSelectedProject().getValue();
            binding.cardListNotice.setVisibility(View.VISIBLE);
            binding.tvListNotice.setText("Filtered to project: " + (proj != null ? proj.getName() : projectIdFilter));
            binding.btnListNoticeAction.setVisibility(View.VISIBLE);
            binding.btnListNoticeAction.setText("Compare Deployments");
            binding.btnListNoticeAction.setOnClickListener(v -> navigateTo(R.id.nav_compare_deployments));
        }

        adapter = new DeploymentAdapter(d -> {
            sessionVm.setSelectedDeployment(d);
            navigateTo(R.id.nav_deployment_detail);
        });
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadDeployments);

        sessionVm.getSessionGeneration().observe(getViewLifecycleOwner(), g -> loadDeployments());
    }

    private void loadDeployments() {
        if (binding == null) return;
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<VercelDeployment>> res = container.deploymentRepository
                    .fetchDeployments(projectIdFilter, stateFilter, null, true);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    adapter.submitList(null);
                    showErrorState(binding.listStatePanel, res, this::loadDeployments);
                    return;
                }
                List<VercelDeployment> deps = res.getData();
                adapter.submitList(deps);
                if (deps == null || deps.isEmpty()) {
                    showEmptyState(binding.listStatePanel, "No Deployments Found",
                            "No deployments match the selected filters.", this::loadDeployments);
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
