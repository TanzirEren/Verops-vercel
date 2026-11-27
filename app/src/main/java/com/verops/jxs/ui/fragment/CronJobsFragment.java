package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.verops.jxs.R;
import com.verops.jxs.adapter.GenericRowAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.DialogSimpleInputBinding;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class CronJobsFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private GenericRowAdapter adapter;
    private final List<VercelProject.CronJobConfig> localDrafts = new ArrayList<>();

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
        binding.tvListNotice.setText("Vercel Cron Jobs are declared in vercel.json inside your deployment and parsed live from your project metadata. Add drafts below to generate a ready-to-commit vercel.json block.");
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Copy vercel.json Crons");
        binding.btnListNoticeAction.setOnClickListener(v -> copyCronsJson());

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Add cron job draft");
        binding.fabListAdd.setOnClickListener(v -> showAddCronDialog());

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadCrons);

        loadCrons();
    }

    private void loadCrons() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) {
            showEmptyState(binding.listStatePanel, "No Project Selected", "Select a project to inspect scheduled Cron Jobs.", null);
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
                    showErrorState(binding.listStatePanel, res, this::loadCrons);
                    return;
                }
                VercelProject proj = res.getData();
                sessionVm.setSelectedProject(proj);
                renderCrons(proj);
            });
        });
    }

    private void renderCrons(VercelProject proj) {
        List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
        List<VercelProject.CronJobConfig> defs = proj.getCrons() != null && proj.getCrons().getDefinitions() != null
                ? proj.getCrons().getDefinitions()
                : new ArrayList<>();

        for (int i = 0; i < defs.size(); i++) {
            VercelProject.CronJobConfig c = defs.get(i);
            String path = c.getPath() != null ? c.getPath() : "/api/cron";
            String sched = c.getSchedule() != null ? c.getSchedule() : "* * * * *";
            rows.add(new GenericRowAdapter.RowItem(
                    "live_" + i,
                    R.drawable.ic_cron,
                    path,
                    TimeFormatter.humanizeCron(sched) + " · " + sched,
                    "ACTIVE",
                    c.getHost() != null ? "Host: " + c.getHost() : "Managed by Vercel Cron",
                    "Test Endpoint",
                    "Open Logs",
                    null,
                    () -> ExternalLinkHelper.openUrl(requireContext(), proj.getProductionUrl() + path),
                    () -> navigateTo(R.id.nav_runtime_logs)
            ));
        }

        for (int i = 0; i < localDrafts.size(); i++) {
            int idx = i;
            VercelProject.CronJobConfig c = localDrafts.get(i);
            rows.add(new GenericRowAdapter.RowItem(
                    "draft_" + i,
                    R.drawable.ic_cron,
                    c.getPath(),
                    TimeFormatter.humanizeCron(c.getSchedule()) + " · " + c.getSchedule(),
                    "DRAFT",
                    "Include in vercel.json and redeploy to activate.",
                    "Copy JSON",
                    "Remove",
                    null,
                    this::copyCronsJson,
                    () -> {
                        localDrafts.remove(idx);
                        renderCrons(proj);
                    }
            ));
        }

        adapter.submitList(rows);
        if (rows.isEmpty()) {
            showEmptyState(binding.listStatePanel, "No Active Cron Jobs",
                    "Tap + to generate a vercel.json cron definition or view existing project crons after deployment.", this::loadCrons);
        } else {
            hideStatePanel(binding.listStatePanel);
        }
    }

    private void showAddCronDialog() {
        DialogSimpleInputBinding db = DialogSimpleInputBinding.inflate(getLayoutInflater());
        db.tvSimpleHelper.setVisibility(View.VISIBLE);
        db.tvSimpleHelper.setText("Define a serverless endpoint path and standard 5-field UTC cron expression.");
        db.tilSimple1.setHint("Endpoint Path (e.g. /api/cron/cleanup)");
        db.etSimple1.setText("/api/cron/sync");
        db.tilSimple2.setVisibility(View.VISIBLE);
        db.tilSimple2.setHint("Cron Expression (e.g. 0 * * * *)");
        db.etSimple2.setText("0 * * * *");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Cron Job Draft")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Add Draft", (d, w) -> {
                    String path = db.etSimple1.getText() != null ? db.etSimple1.getText().toString().trim() : "";
                    String sched = db.etSimple2.getText() != null ? db.etSimple2.getText().toString().trim() : "";
                    if (!path.startsWith("/") || sched.split("\\s+").length != 5) {
                        showToast("Path must start with '/' and cron expression must have 5 fields.");
                        return;
                    }
                    localDrafts.add(new VercelProject.CronJobConfig(path, sched, null));
                    VercelProject p = sessionVm.getSelectedProject().getValue();
                    if (p != null) renderCrons(p);
                })
                .show();
    }

    private void copyCronsJson() {
        List<VercelProject.CronJobConfig> all = new ArrayList<>();
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p != null && p.getCrons() != null && p.getCrons().getDefinitions() != null) {
            all.addAll(p.getCrons().getDefinitions());
        }
        all.addAll(localDrafts);
        StringBuilder sb = new StringBuilder("{\n  \"crons\": [\n");
        for (int i = 0; i < all.size(); i++) {
            VercelProject.CronJobConfig c = all.get(i);
            sb.append("    { \"path\": \"").append(c.getPath()).append("\", \"schedule\": \"").append(c.getSchedule()).append("\" }");
            if (i < all.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n}");
        ExternalLinkHelper.copyToClipboard(requireContext(), "vercel.json Crons", sb.toString());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
