package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.verops.jxs.R;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.VercelDeployment;

public class RedeployFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentListScreenBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        VercelDeployment d = sessionVm.getSelectedDeployment().getValue();
        binding.cardListNotice.setVisibility(View.VISIBLE);
        binding.tvListNotice.setText(
                "Redeployment Manager\n\n"
                        + "Source Deployment: " + (d != null ? d.getUid() : "None") + "\n"
                        + "Project: " + (d != null ? d.getName() : "—") + "\n\n"
                        + getString(R.string.env_redeploy_notice)
        );
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Trigger Fresh Redeploy");
        binding.btnListNoticeAction.setOnClickListener(v -> promptTargetAndRedeploy(d));
    }

    private void promptTargetAndRedeploy(@Nullable VercelDeployment d) {
        if (d == null) {
            showToast("Select a deployment first.");
            return;
        }
        final String[] targets = {"production", "preview"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select Redeploy Target")
                .setItems(targets, (dialog, which) -> {
                    String target = targets[which];
                    container.ioExecutor.execute(() -> {
                        ApiResult<VercelDeployment> res = container.deploymentRepository.redeploy(
                                d.getName(), d.getUid(), target, true);
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                sessionVm.setSelectedDeployment(res.getData());
                                showToast("Redeploy started (" + target + ").");
                                navigateTo(R.id.nav_live_build);
                            } else {
                                showToast(res.getErrorMessage());
                            }
                        });
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
