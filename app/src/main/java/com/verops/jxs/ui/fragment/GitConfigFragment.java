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
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.ExternalLinkHelper;
import java.util.ArrayList;
import java.util.List;

public class GitConfigFragment extends BaseVeropsFragment {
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
        binding.tvListNotice.setText("Inspect linked Git provider, repository slug, and production branch. Linking a new GitHub App OAuth installation requires Vercel Dashboard consent.");
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Git Settings in Dashboard");
        binding.btnListNoticeAction.setOnClickListener(v -> {
            VercelProject p = sessionVm.getSelectedProject().getValue();
            String url = p != null
                    ? "https://vercel.com/dashboard/" + p.getName() + "/settings/git"
                    : "https://vercel.com/account/login-connections";
            ExternalLinkHelper.openUrl(requireContext(), url);
        });

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadGitInfo);

        loadGitInfo();
    }

    private void loadGitInfo() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) {
            showEmptyState(binding.listStatePanel, "No Project Selected", "Select a project to inspect its Git configuration.", null);
            return;
        }
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<VercelProject> res = container.projectRepository.fetchProjectDetail(p.getId());
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess() || res.getData() == null) {
                    showErrorState(binding.listStatePanel, res, this::loadGitInfo);
                    return;
                }
                VercelProject proj = res.getData();
                sessionVm.setSelectedProject(proj);
                renderGitRows(proj);
            });
        });
    }

    private void renderGitRows(VercelProject proj) {
        List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
        VercelProject.ProjectLink link = proj.getLink();
        if (link == null || link.getRepo() == null) {
            rows.add(new GenericRowAdapter.RowItem(
                    "unlinked",
                    R.drawable.ic_github,
                    "No Git Repository Linked",
                    "This project was deployed directly or has not been linked to GitHub/GitLab/Bitbucket.",
                    "UNLINKED",
                    "Use GitHub Import to deploy directly from a connected repository.",
                    "GitHub Import",
                    null,
                    null,
                    () -> navigateTo(R.id.nav_github_import),
                    null
            ));
        } else {
            String provider = link.getType() != null ? link.getType().toUpperCase() : "GITHUB";
            String repoFull = link.getDisplayRepo();
            String branch = link.getProductionBranch() != null ? link.getProductionBranch() : "main";
            rows.add(new GenericRowAdapter.RowItem(
                    "repo",
                    R.drawable.ic_github,
                    repoFull,
                    "Provider: " + provider + " · Repo ID: " + (link.getRepoId() != null ? link.getRepoId() : "N/A"),
                    "CONNECTED",
                    "Production Branch: " + branch,
                    "Open on GitHub",
                    "Trigger Git Build",
                    null,
                    () -> ExternalLinkHelper.openUrl(requireContext(), "https://github.com/" + repoFull),
                    () -> navigateTo(R.id.nav_github_import)
            ));
            rows.add(new GenericRowAdapter.RowItem(
                    "root",
                    R.drawable.ic_folder,
                    "Monorepo & Build Root",
                    "Root Directory: " + (proj.getRootDirectory() != null ? proj.getRootDirectory() : "./"),
                    "CONFIG",
                    "Framework: " + (proj.getFramework() != null ? proj.getFramework() : "auto"),
                    "Project Settings",
                    null,
                    null,
                    () -> navigateTo(R.id.nav_project_settings),
                    null
            ));
        }
        adapter.submitList(rows);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
