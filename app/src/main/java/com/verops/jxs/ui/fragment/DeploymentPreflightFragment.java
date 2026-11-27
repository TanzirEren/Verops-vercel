package com.verops.jxs.ui.fragment;

import android.view.View;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.verops.jxs.R;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.utility.InputValidator;

public class DeploymentPreflightFragment extends BaseDeployWorkflowFragment {

    @Override
    protected void setupWorkflowSpecificUi() {
        binding.cardSourcePicker.setVisibility(View.VISIBLE);
        binding.tvWfTitle.setText("Deployment Configuration & Preflight");
        binding.tvWfSubtitle.setText("Review target environment, framework preset, build/output commands, and queued Environment Variables before launching a GitHub, Folder, or ZIP deployment.");
        binding.btnWfPickSource.setText("Clear Queued Preflight");
        binding.btnWfPickSource.setOnClickListener(v -> {
            sessionVm.resetPendingPreflight();
            binding.etWfRootDir.setText("");
            binding.etWfBuildCmd.setText("");
            binding.etWfOutputDir.setText("");
            binding.etWfInstallCmd.setText("");
            updateEnvCountLabel();
            showToast("Preflight configuration reset.");
        });
        binding.btnWfExecute.setText("Save Preflight & Choose Deployment Source");
    }

    @Override
    protected void onExecuteWorkflow() {
        AppModels.PreflightConfig cfg = collectPreflightConfig();
        if (cfg.getProjectName() != null && !cfg.getProjectName().isEmpty()
                && !InputValidator.isValidProjectName(cfg.getProjectName())) {
            showToast("Project name must be lowercase letters, numbers, dots, underscores, or hyphens.");
            return;
        }
        String[] choices = new String[]{
                "GitHub Repository Import & Deploy",
                "Mobile Folder Upload Deploy",
                "ZIP Archive Upload Deploy"
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Preflight Saved — Select Source")
                .setItems(choices, (d, which) -> {
                    if (which == 0) navigateTo(R.id.nav_github_import);
                    else if (which == 1) navigateTo(R.id.nav_mobile_deploy);
                    else navigateTo(R.id.nav_zip_deploy);
                })
                .show();
    }
}
