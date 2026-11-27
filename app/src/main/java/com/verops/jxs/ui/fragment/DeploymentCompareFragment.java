package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentCompareDeploymentsBinding;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DeploymentCompareFragment extends BaseVeropsFragment {
    private FragmentCompareDeploymentsBinding binding;
    private final List<VercelDeployment> deployments = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentCompareDeploymentsBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        loadDeployments();
    }

    private void loadDeployments() {
        container.ioExecutor.execute(() -> {
            ApiResult<List<VercelDeployment>> res = container.deploymentRepository.fetchDeployments(null, null, null, false);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                if (!res.isSuccess() || res.getData() == null || res.getData().isEmpty()) {
                    binding.tvCmpDiff.setText(res.isSuccess() ? "No deployments available to compare." : res.getErrorMessage());
                    return;
                }
                deployments.clear();
                deployments.addAll(res.getData());
                List<String> labels = new ArrayList<>();
                for (VercelDeployment d : deployments) {
                    labels.add((d.getName() != null ? d.getName() : "deploy") + " [" + d.getReadyState() + "] · "
                            + TimeFormatter.relativeTime(d.getCreatedAt()));
                }
                ArrayAdapter<String> adA = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels);
                ArrayAdapter<String> adB = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels);
                binding.spCmpA.setAdapter(adA);
                binding.spCmpB.setAdapter(adB);
                if (deployments.size() > 1) binding.spCmpB.setSelection(1);

                AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
                    @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { renderDiff(); }
                    @Override public void onNothingSelected(AdapterView<?> parent) {}
                };
                binding.spCmpA.setOnItemSelectedListener(listener);
                binding.spCmpB.setOnItemSelectedListener(listener);
                renderDiff();
            });
        });
    }

    private void renderDiff() {
        if (deployments.isEmpty() || binding == null) return;
        int idxA = binding.spCmpA.getSelectedItemPosition();
        int idxB = binding.spCmpB.getSelectedItemPosition();
        if (idxA < 0 || idxB < 0) return;
        VercelDeployment a = deployments.get(idxA);
        VercelDeployment b = deployments.get(idxB);

        String sb = "DEPLOYMENT COMPARISON\n"
                + "=====================\n"
                + "ID       : " + a.getUid() + "  vs  " + b.getUid() + "\n"
                + "Project  : " + safe(a.getName()) + "  vs  " + safe(b.getName()) + "\n"
                + "State    : " + a.getReadyState() + "  vs  " + b.getReadyState() + "\n"
                + "Target   : " + safe(a.getTarget()) + "  vs  " + safe(b.getTarget()) + "\n"
                + "Branch   : " + safe(a.getGitBranch()) + "  vs  " + safe(b.getGitBranch()) + "\n"
                + "Commit   : " + safe(a.getCommitSha()) + "  vs  " + safe(b.getCommitSha()) + "\n"
                + "Duration : " + TimeFormatter.formatDurationMs(a.getBuildingAt(), a.getReadyAt())
                + "  vs  " + TimeFormatter.formatDurationMs(b.getBuildingAt(), b.getReadyAt()) + "\n"
                + "URL A    : " + a.getHttpsUrl() + "\n"
                + "URL B    : " + b.getHttpsUrl() + "\n";
        binding.tvCmpDiff.setText(sb);
    }

    private String safe(String s) {
        return (s == null || s.isEmpty()) ? "—" : s;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
