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
import com.verops.jxs.utility.ExternalLinkHelper;
import java.util.ArrayList;
import java.util.List;

public class RoutingConfigFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private GenericRowAdapter adapter;
    private final List<InfraModels.RoutingRule> routingRules = new ArrayList<>();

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
        binding.tvListNotice.setText("Design Rewrites, Security Headers, and Clean URL routing rules for vercel.json. Copy the generated JSON into your project root before deploying.");
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Copy Routing JSON");
        binding.btnListNoticeAction.setOnClickListener(v -> copyRoutingJson());

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Add routing rule");
        binding.fabListAdd.setOnClickListener(v -> showAddRoutingDialog());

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
        for (int i = 0; i < routingRules.size(); i++) {
            int idx = i;
            InfraModels.RoutingRule r = routingRules.get(i);
            rows.add(new GenericRowAdapter.RowItem(
                    "rt_" + i,
                    R.drawable.ic_routing,
                    r.getType() + ": " + r.getSource(),
                    "Target / Header: " + r.getDestinationOrValue(),
                    r.getType().toUpperCase(),
                    "Included in exported vercel.json routing manifest.",
                    "Copy JSON",
                    "Remove",
                    null,
                    this::copyRoutingJson,
                    () -> {
                        routingRules.remove(idx);
                        render();
                    }
            ));
        }

        adapter.submitList(rows);
        if (rows.isEmpty()) {
            showEmptyState(binding.listStatePanel, "No Routing Rules Drafted",
                    "Tap + to add a Rewrite or Cache/Security Header rule for vercel.json.", null);
        } else {
            hideStatePanel(binding.listStatePanel);
        }
    }

    private void showAddRoutingDialog() {
        DialogSimpleInputBinding db = DialogSimpleInputBinding.inflate(getLayoutInflater());
        db.tilSimple1.setHint("Source Pattern (e.g. /api/(.*))");
        db.etSimple1.setText("/proxy/:path*");
        db.tilSimple2.setVisibility(View.VISIBLE);
        db.tilSimple2.setHint("Destination URL or Header Value");
        db.etSimple2.setText("https://api.example.com/:path*");
        db.swSimpleToggle.setVisibility(View.VISIBLE);
        db.swSimpleToggle.setText("Configure as Header rule (off = Rewrite)");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Routing Rule")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Add", (d, w) -> {
                    String src = db.etSimple1.getText() != null ? db.etSimple1.getText().toString().trim() : "";
                    String dst = db.etSimple2.getText() != null ? db.etSimple2.getText().toString().trim() : "";
                    if (!src.startsWith("/") || dst.isEmpty()) {
                        showToast("Source must start with '/' and target/header value is required.");
                        return;
                    }
                    String type = db.swSimpleToggle.isChecked() ? "Header" : "Rewrite";
                    routingRules.add(new InfraModels.RoutingRule(type, src, dst));
                    render();
                })
                .show();
    }

    private void copyRoutingJson() {
        List<InfraModels.RoutingRule> rewrites = new ArrayList<>();
        List<InfraModels.RoutingRule> headers = new ArrayList<>();
        for (InfraModels.RoutingRule r : routingRules) {
            if ("Header".equals(r.getType())) headers.add(r);
            else rewrites.add(r);
        }
        StringBuilder sb = new StringBuilder("{\n  \"cleanUrls\": true,\n  \"rewrites\": [\n");
        for (int i = 0; i < rewrites.size(); i++) {
            InfraModels.RoutingRule r = rewrites.get(i);
            sb.append("    { \"source\": \"").append(r.getSource())
                    .append("\", \"destination\": \"").append(r.getDestinationOrValue()).append("\" }");
            if (i < rewrites.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n  \"headers\": [\n");
        for (int i = 0; i < headers.size(); i++) {
            InfraModels.RoutingRule h = headers.get(i);
            sb.append("    { \"source\": \"").append(h.getSource())
                    .append("\", \"headers\": [{ \"key\": \"Cache-Control\", \"value\": \"")
                    .append(h.getDestinationOrValue()).append("\" }] }");
            if (i < headers.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n}");
        ExternalLinkHelper.copyToClipboard(requireContext(), "vercel.json Routing", sb.toString());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
