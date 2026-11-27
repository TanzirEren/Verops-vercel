package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.verops.jxs.R;
import com.verops.jxs.databinding.FragmentProjectDetailBinding;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.GlassStyleHelper;
import com.verops.jxs.utility.TimeFormatter;

public class ProjectDetailFragment extends BaseVeropsFragment {
    private FragmentProjectDetailBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentProjectDetailBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionVm.getSelectedProject().observe(getViewLifecycleOwner(), this::bindProject);

        binding.btnPdDeployments.setOnClickListener(v -> {
            VercelProject p = sessionVm.getSelectedProject().getValue();
            Bundle args = new Bundle();
            if (p != null) args.putString("projectId", p.getId());
            navigateTo(R.id.nav_deployments, args);
        });
        binding.btnPdEnvVars.setOnClickListener(v -> navigateTo(R.id.nav_env_vars));
        binding.btnPdDomains.setOnClickListener(v -> navigateTo(R.id.nav_domains));
        binding.btnPdSettings.setOnClickListener(v -> navigateTo(R.id.nav_project_settings));
        binding.btnPdGit.setOnClickListener(v -> navigateTo(R.id.nav_git_config));
        binding.btnPdCrons.setOnClickListener(v -> navigateTo(R.id.nav_cron_jobs));
        binding.btnPdRedirects.setOnClickListener(v -> navigateTo(R.id.nav_redirects));
        binding.btnPdRouting.setOnClickListener(v -> navigateTo(R.id.nav_routing));
        binding.btnPdFirewall.setOnClickListener(v -> navigateTo(R.id.nav_firewall));
        binding.btnPdRollback.setOnClickListener(v -> navigateTo(R.id.nav_rollback));
        binding.btnPdWebhooks.setOnClickListener(v -> navigateTo(R.id.nav_webhooks));
        binding.btnPdActivity.setOnClickListener(v -> navigateTo(R.id.nav_activity));
        binding.btnPdRedeploy.setOnClickListener(v -> {
            VercelProject p = sessionVm.getSelectedProject().getValue();
            if (p != null && p.getPrimaryDeployment() != null) {
                sessionVm.setSelectedDeployment(p.getPrimaryDeployment());
                navigateTo(R.id.nav_redeploy);
            } else {
                showToast("No existing deployment to redeploy. Use Deploy workflows to create one.");
            }
        });
    }

    private void bindProject(VercelProject p) {
        if (p == null || binding == null) return;
        binding.tvPdName.setText(p.getName());
        binding.tvPdUrl.setText(p.getProductionUrl());
        VercelDeployment latest = p.getPrimaryDeployment();
        GlassStyleHelper.styleDeploymentStateBadge(binding.tvPdStatus, latest != null ? latest.getReadyState() : "IDLE");

        String fw = p.getFramework() != null ? p.getFramework() : "other";
        String repo = p.getLink() != null ? p.getLink().getDisplayRepo() : "Direct Upload";
        String node = p.getNodeVersion() != null ? p.getNodeVersion() : "20.x";
        binding.tvPdMeta.setText("Framework: " + fw + " · Node: " + node + " · Repo: " + repo
                + " · Updated " + TimeFormatter.relativeTime(p.getUpdatedAt()));

        binding.btnPdOpenLive.setOnClickListener(v ->
                ExternalLinkHelper.openUrl(requireContext(), p.getProductionUrl()));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
