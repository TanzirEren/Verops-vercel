package com.verops.jxs.ui.fragment;

import android.view.View;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.GitModels;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.InputValidator;
import java.util.List;

public class GitHubImportFragment extends BaseDeployWorkflowFragment {
    private GitModels.GitRepoItem selectedRepo;

    @Override
    protected void setupWorkflowSpecificUi() {
        binding.tvWfTitle.setText("GitHub Repository Deployment");
        binding.tvWfSubtitle.setText("Search repositories connected to your Vercel GitHub App integration, choose a branch, configure preflight, and start a build.");
        binding.tilRepoSearch.setVisibility(View.VISIBLE);
        binding.tilGitBranch.setVisibility(View.VISIBLE);
        binding.btnWfPickSource.setText("Load & Select Repository");
        binding.btnWfExecute.setText("Deploy from GitHub");

        binding.btnWfPickSource.setOnClickListener(v -> loadReposAndPick());
        binding.tilGitBranch.setEndIconMode(com.google.android.material.textfield.TextInputLayout.END_ICON_CUSTOM);
        binding.tilGitBranch.setEndIconDrawable(com.verops.jxs.R.drawable.ic_refresh);
        binding.tilGitBranch.setEndIconOnClickListener(v -> loadBranchesDialog());
    }

    private void loadReposAndPick() {
        String query = binding.etRepoSearch.getText() != null ? binding.etRepoSearch.getText().toString().trim() : "";
        binding.btnWfPickSource.setEnabled(false);
        binding.btnWfPickSource.setText("Searching GitHub...");
        container.ioExecutor.execute(() -> {
            ApiResult<List<GitModels.GitRepoItem>> res = container.projectRepository.searchGitHubRepos(query);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.btnWfPickSource.setEnabled(true);
                binding.btnWfPickSource.setText("Load & Select Repository");
                if (!res.isSuccess()) {
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle("GitHub Repository Lookup")
                            .setMessage(res.getErrorMessage() + "\n\nEnsure your GitHub account is connected to Vercel.")
                            .setNegativeButton("Close", null)
                            .setPositiveButton("Open Vercel Import", (d, w) -> ExternalLinkHelper.openUrl(requireContext(), "https://vercel.com/new"))
                            .show();
                    return;
                }
                List<GitModels.GitRepoItem> repos = res.getData();
                if (repos == null || repos.isEmpty()) {
                    showToast("No matching GitHub repositories found.");
                    return;
                }
                String[] labels = new String[repos.size()];
                for (int i = 0; i < repos.size(); i++) {
                    GitModels.GitRepoItem r = repos.get(i);
                    labels[i] = r.getDisplayFullName() + (r.isPrivate() ? " (Private)" : " (Public)") + " · " + r.getDefaultBranch();
                }
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Select GitHub Repository")
                        .setItems(labels, (d, which) -> {
                            selectedRepo = repos.get(which);
                            binding.tvWfSelectedSummary.setVisibility(View.VISIBLE);
                            binding.tvWfSelectedSummary.setText("Selected: " + selectedRepo.getDisplayFullName() + " (ID: " + selectedRepo.getId() + ")");
                            binding.etGitBranch.setText(selectedRepo.getDefaultBranch());
                            if (binding.etWfProjectName.getText() == null || binding.etWfProjectName.getText().toString().trim().isEmpty()) {
                                String sanitized = selectedRepo.getRepoName().toLowerCase().replaceAll("[^a-z0-9._-]", "-");
                                binding.etWfProjectName.setText(sanitized);
                            }
                        })
                        .show();
            });
        });
    }

    private void loadBranchesDialog() {
        if (selectedRepo == null) {
            showToast("Select a repository first.");
            return;
        }
        String org = selectedRepo.getOrg();
        String repo = selectedRepo.getRepoName();
        if (org.isEmpty() || repo.isEmpty()) return;
        container.ioExecutor.execute(() -> {
            ApiResult<List<GitModels.GitBranchItem>> res = container.projectRepository.fetchGitHubBranches(org, repo);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                if (!res.isSuccess() || res.getData() == null || res.getData().isEmpty()) {
                    showToast("Could not list public branches; type branch name manually.");
                    return;
                }
                List<GitModels.GitBranchItem> branches = res.getData();
                String[] names = new String[branches.size()];
                for (int i = 0; i < branches.size(); i++) names[i] = branches.get(i).getName();
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Select Branch")
                        .setItems(names, (d, which) -> binding.etGitBranch.setText(names[which]))
                        .show();
            });
        });
    }

    @Override
    protected void onExecuteWorkflow() {
        if (selectedRepo == null) {
            showToast("Select a GitHub repository first.");
            return;
        }
        AppModels.PreflightConfig cfg = collectPreflightConfig();
        if (!InputValidator.isValidProjectName(cfg.getProjectName())) {
            showToast("Enter a valid lowercase Vercel project name.");
            return;
        }
        String branch = binding.etGitBranch.getText() != null ? binding.etGitBranch.getText().toString().trim() : "main";
        if (branch.isEmpty()) branch = "main";

        binding.btnWfExecute.setEnabled(false);
        binding.pbWfUpload.setVisibility(View.VISIBLE);
        binding.pbWfUpload.setIndeterminate(true);
        binding.tvWfProgressStatus.setVisibility(View.VISIBLE);
        binding.tvWfProgressStatus.setText("Triggering GitHub deployment on branch " + branch + "...");

        String finalBranch = branch;
        container.ioExecutor.execute(() -> {
            ApiResult<VercelDeployment> res = container.deploymentRepository.createGitDeployment(
                    cfg.getProjectName(),
                    selectedRepo.getOrg(),
                    selectedRepo.getRepoName(),
                    selectedRepo.getId() > 0 ? selectedRepo.getId() : null,
                    finalBranch,
                    cfg
            );
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.btnWfExecute.setEnabled(true);
                binding.pbWfUpload.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    binding.tvWfProgressStatus.setText("Deployment error: " + res.getErrorMessage());
                    showToast(res.getErrorMessage());
                    return;
                }
                navigateToLiveDeployment(res.getData());
            });
        });
    }
}
