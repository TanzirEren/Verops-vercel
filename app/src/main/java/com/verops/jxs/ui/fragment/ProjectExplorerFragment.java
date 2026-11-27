package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.chip.Chip;
import com.verops.jxs.R;
import com.verops.jxs.adapter.ProjectAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.VercelProject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ProjectExplorerFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private ProjectAdapter adapter;
    private final List<VercelProject> allProjects = new ArrayList<>();
    private String selectedFramework = "All";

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
        binding.tilListSearch.setHint("Search projects by name or framework");
        binding.hsvFilterChips.setVisibility(View.VISIBLE);
        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Create project");
        binding.fabListAdd.setOnClickListener(v -> navigateTo(R.id.nav_create_project));

        for (String fw : Arrays.asList("All", "nextjs", "vite", "astro", "other")) {
            Chip chip = new Chip(requireContext());
            chip.setText(fw);
            chip.setCheckable(true);
            chip.setChecked("All".equals(fw));
            chip.setOnClickListener(v -> {
                selectedFramework = fw;
                applyFilter();
            });
            binding.chipGroupFilters.addView(chip);
        }

        adapter = new ProjectAdapter(new ProjectAdapter.Listener() {
            @Override
            public void onProjectClick(VercelProject project) {
                sessionVm.setSelectedProject(project);
                navigateTo(R.id.nav_project_detail);
            }

            @Override
            public void onProjectMenuClick(VercelProject project, View anchor) {
                showContextMenu(project, anchor);
            }
        });
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadProjects);

        binding.etListSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilter(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        sessionVm.getSessionGeneration().observe(getViewLifecycleOwner(), g -> loadProjects());
    }

    private void showContextMenu(VercelProject p, View anchor) {
        sessionVm.setSelectedProject(p);
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenu().add(0, 1, 0, "Project Details");
        popup.getMenu().add(0, 2, 1, "Environment Variables");
        popup.getMenu().add(0, 3, 2, "Custom Domains");
        popup.getMenu().add(0, 4, 3, "Project Settings");
        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: navigateTo(R.id.nav_project_detail); return true;
                case 2: navigateTo(R.id.nav_env_vars); return true;
                case 3: navigateTo(R.id.nav_domains); return true;
                case 4: navigateTo(R.id.nav_project_settings); return true;
                default: return false;
            }
        });
        popup.show();
    }

    private void loadProjects() {
        if (binding == null) return;
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<VercelProject>> res = container.projectRepository.fetchProjects(null, true);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    allProjects.clear();
                    adapter.submitList(null);
                    showErrorState(binding.listStatePanel, res, this::loadProjects);
                    return;
                }
                allProjects.clear();
                if (res.getData() != null) allProjects.addAll(res.getData());
                applyFilter();
            });
        });
    }

    private void applyFilter() {
        if (binding == null) return;
        String q = binding.etListSearch.getText() != null
                ? binding.etListSearch.getText().toString().trim().toLowerCase() : "";
        List<VercelProject> filtered = new ArrayList<>();
        for (VercelProject p : allProjects) {
            String fw = p.getFramework() != null ? p.getFramework() : "other";
            boolean matchesFw = "All".equals(selectedFramework) || fw.equalsIgnoreCase(selectedFramework);
            boolean matchesQ = q.isEmpty() || (p.getName() != null && p.getName().toLowerCase().contains(q))
                    || fw.toLowerCase().contains(q);
            if (matchesFw && matchesQ) filtered.add(p);
        }
        adapter.submitList(filtered);
        if (filtered.isEmpty()) {
            showEmptyState(binding.listStatePanel, "No Matching Projects",
                    "Tap + to create a project or adjust your search/framework filters.", this::loadProjects);
        } else {
            hideStatePanel(binding.listStatePanel);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
