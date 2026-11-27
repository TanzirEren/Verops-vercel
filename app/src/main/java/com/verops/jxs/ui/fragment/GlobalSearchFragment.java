package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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

public class GlobalSearchFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private GenericRowAdapter adapter;
    private final List<VercelProject> cachedProjects = new ArrayList<>();
    private final List<VercelDeployment> cachedDeployments = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentListScreenBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.tilListSearch.setVisibility(View.VISIBLE);
        binding.tilListSearch.setHint("Search projects, deployments, or VEROPS modules...");
        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadIndex);

        binding.etListSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterAndRender(s != null ? s.toString() : "");
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadIndex();
    }

    private void loadIndex() {
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<VercelProject>> pRes = container.projectRepository.fetchProjects(null, false);
            ApiResult<List<VercelDeployment>> dRes = container.deploymentRepository.fetchDeployments(null, null, null, false);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                cachedProjects.clear();
                cachedDeployments.clear();
                if (pRes.isSuccess() && pRes.getData() != null) cachedProjects.addAll(pRes.getData());
                if (dRes.isSuccess() && dRes.getData() != null) cachedDeployments.addAll(dRes.getData());
                String q = binding.etListSearch.getText() != null ? binding.etListSearch.getText().toString() : "";
                filterAndRender(q);
            });
        });
    }

    private void filterAndRender(String rawQuery) {
        String q = rawQuery.trim().toLowerCase();
        List<GenericRowAdapter.RowItem> rows = new ArrayList<>();

        for (VercelProject p : cachedProjects) {
            if (q.isEmpty() || (p.getName() != null && p.getName().toLowerCase().contains(q))) {
                rows.add(new GenericRowAdapter.RowItem(
                        "p_" + p.getId(),
                        R.drawable.ic_projects,
                        "Project: " + p.getName(),
                        p.getProductionUrl(),
                        p.getPrimaryDeployment() != null ? p.getPrimaryDeployment().getReadyState() : "IDLE",
                        "Updated " + TimeFormatter.relativeTime(p.getUpdatedAt()),
                        "Open Project", null,
                        () -> {
                            sessionVm.setSelectedProject(p);
                            navigateTo(R.id.nav_project_detail);
                        },
                        () -> {
                            sessionVm.setSelectedProject(p);
                            navigateTo(R.id.nav_project_detail);
                        },
                        null
                ));
            }
        }

        for (VercelDeployment d : cachedDeployments) {
            String title = d.getName() != null ? d.getName() : d.getUid();
            if (!q.isEmpty() && (title.toLowerCase().contains(q)
                    || (d.getUrl() != null && d.getUrl().toLowerCase().contains(q))
                    || (d.getCommitMessage() != null && d.getCommitMessage().toLowerCase().contains(q)))) {
                rows.add(new GenericRowAdapter.RowItem(
                        "d_" + d.getUid(),
                        R.drawable.ic_deployments,
                        "Deploy: " + title,
                        d.getHttpsUrl(),
                        d.getReadyState(),
                        TimeFormatter.relativeTime(d.getCreatedAt()),
                        "Inspect", null,
                        () -> {
                            sessionVm.setSelectedDeployment(d);
                            navigateTo(R.id.nav_deployment_detail);
                        },
                        () -> {
                            sessionVm.setSelectedDeployment(d);
                            navigateTo(R.id.nav_deployment_detail);
                        },
                        null
                ));
            }
        }

        addModuleMatch(rows, q, "Telegram Bot Wizard", "Deploy webhook bot + register Telegram", R.drawable.ic_telegram, R.id.nav_telegram_wizard);
        addModuleMatch(rows, q, "Edge Config Manager", "Key-value stores & flags", R.drawable.ic_edge_config, R.id.nav_edge_config);
        addModuleMatch(rows, q, "Firewall / WAF Manager", "Attack Challenge Mode & protection", R.drawable.ic_firewall, R.id.nav_firewall);
        addModuleMatch(rows, q, "API Request Inspector", "Live redacted HTTP traces & rate limits", R.drawable.ic_terminal, R.id.nav_api_inspector);
        addModuleMatch(rows, q, "GitHub Repository Import", "Select repo & branch to deploy", R.drawable.ic_github, R.id.nav_github_import);
        addModuleMatch(rows, q, "Mobile Folder / ZIP Deploy", "Direct SAF or ZIP upload deployment", R.drawable.ic_folder, R.id.nav_mobile_deploy);
        addModuleMatch(rows, q, "Account & Team Manager", "Multi-account tokens & teams", R.drawable.ic_account, R.id.nav_accounts);

        adapter.submitList(rows);
        if (rows.isEmpty()) {
            showEmptyState(binding.listStatePanel, "No Matches Found",
                    "Try searching a project name, deployment URL, or VEROPS tool.", this::loadIndex);
        } else {
            hideStatePanel(binding.listStatePanel);
        }
    }

    private void addModuleMatch(List<GenericRowAdapter.RowItem> rows, String q, String title, String subtitle, int icon, int destId) {
        if (q.isEmpty() || title.toLowerCase().contains(q) || subtitle.toLowerCase().contains(q)) {
            rows.add(new GenericRowAdapter.RowItem(
                    "mod_" + destId,
                    icon,
                    title,
                    subtitle,
                    "MODULE",
                    null,
                    "Open", null,
                    () -> navigateTo(destId),
                    () -> navigateTo(destId),
                    null
            ));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
