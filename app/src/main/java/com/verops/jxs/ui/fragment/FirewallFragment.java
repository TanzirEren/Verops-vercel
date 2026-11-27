package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentFirewallBinding;
import com.verops.jxs.model.InfraModels;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.ExternalLinkHelper;

public class FirewallFragment extends BaseVeropsFragment {
    private FragmentFirewallBinding binding;
    private InfraModels.FirewallConfig currentConfig;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentFirewallBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnFwSave.setOnClickListener(v -> saveConfig());
        binding.btnFwDashboard.setOnClickListener(v -> {
            VercelProject p = sessionVm.getSelectedProject().getValue();
            String url = p != null
                    ? "https://vercel.com/dashboard/" + p.getName() + "/firewall"
                    : "https://vercel.com/dashboard";
            ExternalLinkHelper.openUrl(requireContext(), url);
        });

        loadConfig();
    }

    private void loadConfig() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) {
            binding.fwSkeleton.skeletonContainer.setVisibility(View.GONE);
            binding.cardFwControls.setVisibility(View.GONE);
            showEmptyState(binding.fwStatePanel, "No Project Selected", "Select a Vercel project first to manage Firewall / WAF settings.", null);
            return;
        }
        binding.fwSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        binding.cardFwControls.setVisibility(View.GONE);
        hideStatePanel(binding.fwStatePanel);

        container.ioExecutor.execute(() -> {
            ApiResult<InfraModels.FirewallConfig> res = container.infraToolsRepository.fetchFirewallConfig(p.getId());
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.fwSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess() || res.getData() == null) {
                    binding.cardFwControls.setVisibility(View.VISIBLE);
                    showErrorState(binding.fwStatePanel, res, this::loadConfig);
                    return;
                }
                currentConfig = res.getData();
                binding.cardFwControls.setVisibility(View.VISIBLE);
                binding.swFwEnabled.setChecked(currentConfig.isFirewallEnabled());
                binding.swFwAttackMode.setChecked(currentConfig.isAttackModeEnabled());
            });
        });
    }

    private void saveConfig() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) return;
        InfraModels.FirewallConfig req = currentConfig != null ? currentConfig : new InfraModels.FirewallConfig();
        req.setFirewallEnabled(binding.swFwEnabled.isChecked());
        req.setAttackModeEnabled(binding.swFwAttackMode.isChecked());

        binding.btnFwSave.setEnabled(false);
        container.ioExecutor.execute(() -> {
            ApiResult<InfraModels.FirewallConfig> res = container.infraToolsRepository.updateFirewallConfig(p.getId(), req);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.btnFwSave.setEnabled(true);
                if (!res.isSuccess()) {
                    showToast(res.getErrorMessage());
                    return;
                }
                showToast("Firewall configuration updated.");
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
