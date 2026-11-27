package com.verops.jxs.ui.fragment;

import android.view.View;
import com.verops.jxs.R;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.EnvVariable;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.InputValidator;

public class CreateProjectFragment extends BaseDeployWorkflowFragment {

    @Override
    protected void setupWorkflowSpecificUi() {
        binding.cardSourcePicker.setVisibility(View.VISIBLE);
        binding.tvWfTitle.setText("Create New Vercel Project");
        binding.tvWfSubtitle.setText("Create a project container with framework presets and environment variables, then deploy via GitHub or Mobile Upload.");
        binding.btnWfPickSource.setVisibility(View.GONE);
        binding.tilRepoSearch.setVisibility(View.GONE);
        binding.tilGitBranch.setVisibility(View.GONE);
        binding.rgWfTarget.setVisibility(View.GONE);
        binding.btnWfExecute.setText("Create Project");
    }

    @Override
    protected void onExecuteWorkflow() {
        AppModels.PreflightConfig cfg = collectPreflightConfig();
        if (!InputValidator.isValidProjectName(cfg.getProjectName())) {
            showToast("Enter a valid lowercase project name (letters, digits, hyphens).");
            return;
        }
        binding.btnWfExecute.setEnabled(false);
        binding.pbWfUpload.setVisibility(View.VISIBLE);
        binding.pbWfUpload.setIndeterminate(true);
        binding.tvWfProgressStatus.setVisibility(View.VISIBLE);
        binding.tvWfProgressStatus.setText("Creating project " + cfg.getProjectName() + "...");

        VercelProject.CreateProjectRequest req = new VercelProject.CreateProjectRequest();
        req.setName(cfg.getProjectName());
        req.setFramework(cfg.getFramework());
        req.setRootDirectory(cfg.getRootDirectory());
        req.setBuildCommand(cfg.getBuildCommand());
        req.setOutputDirectory(cfg.getOutputDirectory());
        req.setInstallCommand(cfg.getInstallCommand());

        container.ioExecutor.execute(() -> {
            ApiResult<VercelProject> res = container.projectRepository.createProject(req);
            if (res.isSuccess() && res.getData() != null && !cfg.getPendingEnvVars().isEmpty()) {
                for (EnvVariable.UpsertEnvRequest env : cfg.getPendingEnvVars()) {
                    container.envVarRepository.createOrUpsertEnvVar(res.getData().getId(), env);
                }
            }
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.btnWfExecute.setEnabled(true);
                binding.pbWfUpload.setVisibility(View.GONE);
                if (!res.isSuccess() || res.getData() == null) {
                    binding.tvWfProgressStatus.setText("Failed: " + res.getErrorMessage());
                    showToast(res.getErrorMessage());
                    return;
                }
                showToast("Project '" + res.getData().getName() + "' created.");
                sessionVm.setSelectedProject(res.getData());
                sessionVm.resetPendingPreflight();
                navigateTo(R.id.nav_project_detail);
            });
        });
    }
}
