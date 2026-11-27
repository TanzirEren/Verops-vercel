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
import com.verops.jxs.databinding.DialogSimpleInputBinding;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.InfraModels;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.ExternalLinkHelper;
import java.util.ArrayList;
import java.util.List;

public class RedirectsFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private GenericRowAdapter adapter;
    private final List<InfraModels.RedirectRule> rules = new ArrayList<>();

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
        binding.tvListNotice.setText("Compose, test, and export vercel.json redirect rules (307 temporary or 308 permanent). Bulk redirects can also be managed in Vercel Dashboard.");
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Copy redirects JSON");
        binding.btnListNoticeAction.setOnClickListener(v -> copyRedirectsJson());

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Add redirect rule");
        binding.fabListAdd.setOnClickListener(v -> showAddRedirectDialog());

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(() -> {
            binding.swipeList.setRefreshing(false);
            render();
        });

        render();
    }

    private void render() {
        List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
        VercelProject p = sessionVm.getSelectedProject().getValue();
        String baseUrl = p != null ? p.getProductionUrl() : "https://your-app.vercel.app";

        for (int i = 0; i < rules.size(); i++) {
            int idx = i;
            InfraModels.RedirectRule r = rules.get(i);
            rows.add(new GenericRowAdapter.RowItem(
                    "red_" + i,
                    R.drawable.ic_redirect,
                    r.getSource() + " -> " + r.getDestination(),
                    (r.isPermanent() ? "308 Permanent" : "307 Temporary") + " · Test: " + baseUrl + r.getSource(),
                    r.isPermanent() ? "308" : "307",
                    "Add exported rule to vercel.json or Bulk Redirects.",
                    "Test Path",
                    "Delete",
                    null,
                    () -> ExternalLinkHelper.openUrl(requireContext(), baseUrl + r.getSource()),
                    () -> {
                        rules.remove(idx);
                        render();
                    }
            ));
        }

        adapter.submitList(rows);
        if (rows.isEmpty()) {
            showEmptyState(binding.listStatePanel, "No Redirect Rules Queued",
                    "Tap + to define a source/destination redirect rule and generate valid vercel.json config.", null);
        } else {
            hideStatePanel(binding.listStatePanel);
        }
    }

    private void showAddRedirectDialog() {
        DialogSimpleInputBinding db = DialogSimpleInputBinding.inflate(getLayoutInflater());
        db.tilSimple1.setHint("Source Path (e.g. /old-docs)");
        db.etSimple1.setText("/old-page");
        db.tilSimple2.setVisibility(View.VISIBLE);
        db.tilSimple2.setHint("Destination Path or URL (e.g. /docs)");
        db.etSimple2.setText("/new-page");
        db.swSimpleToggle.setVisibility(View.VISIBLE);
        db.swSimpleToggle.setText("Permanent Redirect (308)");
        db.swSimpleToggle.setChecked(true);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Redirect Rule")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Add", (d, w) -> {
                    String src = db.etSimple1.getText() != null ? db.etSimple1.getText().toString().trim() : "";
                    String dst = db.etSimple2.getText() != null ? db.etSimple2.getText().toString().trim() : "";
                    if (!src.startsWith("/") || dst.isEmpty()) {
                        showToast("Source must start with '/' and destination is required.");
                        return;
                    }
                    rules.add(new InfraModels.RedirectRule(src, dst, db.swSimpleToggle.isChecked()));
                    render();
                })
                .show();
    }

    private void copyRedirectsJson() {
        StringBuilder sb = new StringBuilder("{\n  \"redirects\": [\n");
        for (int i = 0; i < rules.size(); i++) {
            InfraModels.RedirectRule r = rules.get(i);
            sb.append("    { \"source\": \"").append(r.getSource())
                    .append("\", \"destination\": \"").append(r.getDestination())
                    .append("\", \"permanent\": ").append(r.isPermanent()).append(" }");
            if (i < rules.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n}");
        ExternalLinkHelper.copyToClipboard(requireContext(), "vercel.json Redirects", sb.toString());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
