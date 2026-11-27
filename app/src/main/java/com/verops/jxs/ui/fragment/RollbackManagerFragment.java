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
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class RollbackManagerFragment extends BaseVeropsFragment {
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
        binding.tvListNotice.setText("Instant Rollback points Production aliases back to a prior READY deployment without rebuilding.");

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadCandidates);
        loadCandidates();
    }

    private void loadCandidates() {
        VercelProject proj = sessionVm.getSelectedProject().getValue();
        VercelDeployment dep = sessionVm.getSelectedDeployment().getValue();
        String projectId = proj != null ? proj.getId() : (dep != null ? dep.getProjectId() : null);
        if (projectId == null || binding == null) return;

        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<VercelDeployment>> res = container.deploymentRepository
                    .fetchDeployments(projectId, "READY", "production", true);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    showErrorState(binding.listStatePanel, res, this::loadCandidates);
                    return;
                }
                List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
                if (res.getData() != null) {
                    for (VercelDeployment d : res.getData()) {
                        rows.add(new GenericRowAdapter.RowItem(
                                d.getUid(),
                                R.drawable.ic_rollback,
                                d.getCommitMessage() != null ? d.getCommitMessage() : d.getUid(),
                                TimeFormatter.formatDateTime(d.getCreatedAt()) + " · " + (d.getGitBranch() != null ? d.getGitBranch() : "manual"),
                                d.getReadyState(),
                                d.getHttpsUrl(),
                                "Rollback Here",
                                null,
                                null,
                                () -> confirmDestructive("Confirm Instant Rollback",
                                        "Switch production traffic back to deployment " + d.getUid() + "?",
                                        "Rollback",
                                        () -> performRollback(projectId, d.getUid())),
                                null
                        ));
                    }
                }
                adapter.submitList(rows);
                if (rows.isEmpty()) {
                    showEmptyState(binding.listStatePanel, "No Rollback Targets",
                            "No previous READY production deployments were found for this project.", this::loadCandidates);
                }
            });
        });
    }

    private void performRollback(String projectId, String deploymentId) {
        container.ioExecutor.execute(() -> {
            ApiResult<Void> res = container.deploymentRepository.rollbackDeployment(projectId, deploymentId);
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                showToast(res.isSuccess() ? "Production rolled back successfully." : res.getErrorMessage());
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
