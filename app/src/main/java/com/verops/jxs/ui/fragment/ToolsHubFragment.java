package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.verops.jxs.R;
import com.verops.jxs.databinding.FragmentToolsHubBinding;

public class ToolsHubFragment extends BaseVeropsFragment {
    private FragmentToolsHubBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentToolsHubBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnHubCreateProject.setOnClickListener(v -> navigateTo(R.id.nav_create_project));
        binding.btnHubGithub.setOnClickListener(v -> navigateTo(R.id.nav_github_import));
        binding.btnHubFolder.setOnClickListener(v -> navigateTo(R.id.nav_mobile_deploy));
        binding.btnHubZip.setOnClickListener(v -> navigateTo(R.id.nav_zip_deploy));
        binding.btnHubTgBots.setOnClickListener(v -> navigateTo(R.id.nav_telegram_bots));
        binding.btnHubTgWizard.setOnClickListener(v -> navigateTo(R.id.nav_telegram_wizard));
        binding.btnHubEdgeConfig.setOnClickListener(v -> navigateTo(R.id.nav_edge_config));
        binding.btnHubWebhooks.setOnClickListener(v -> navigateTo(R.id.nav_webhooks));
        binding.btnHubCompare.setOnClickListener(v -> navigateTo(R.id.nav_compare_deployments));
        binding.btnHubInspector.setOnClickListener(v -> navigateTo(R.id.nav_api_inspector));
        binding.btnHubActivity.setOnClickListener(v -> navigateTo(R.id.nav_activity));
        binding.btnHubAccounts.setOnClickListener(v -> navigateTo(R.id.nav_accounts));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
