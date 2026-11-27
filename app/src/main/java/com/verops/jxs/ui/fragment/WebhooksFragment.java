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
import com.verops.jxs.model.InfraModels;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.InputValidator;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class WebhooksFragment extends BaseVeropsFragment {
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
        binding.tvListNotice.setText("Subscribe HTTPS endpoints to real-time Vercel deployment lifecycle events.");

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Create webhook");
        binding.fabListAdd.setOnClickListener(v -> showCreateWebhookDialog());

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadWebhooks);

        loadWebhooks();
    }

    private void loadWebhooks() {
        VercelProject sel = sessionVm.getSelectedProject().getValue();
        String projectId = sel != null ? sel.getId() : null;
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<InfraModels.WebhookItem>> res = container.infraToolsRepository.fetchWebhooks(projectId);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    adapter.submitList(null);
                    showErrorState(binding.listStatePanel, res, this::loadWebhooks);
                    return;
                }
                List<InfraModels.WebhookItem> items = res.getData();
                if (items == null || items.isEmpty()) {
                    adapter.submitList(null);
                    showEmptyState(binding.listStatePanel, "No Webhooks Configured",
                            "Tap + to register a new HTTPS webhook listener.", this::loadWebhooks);
                    return;
                }
                hideStatePanel(binding.listStatePanel);
                List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
                for (InfraModels.WebhookItem w : items) {
                    String eventsStr = w.getEvents() != null ? String.join(", ", w.getEvents()) : "all";
                    rows.add(new GenericRowAdapter.RowItem(
                            w.getId(),
                            R.drawable.ic_webhook,
                            w.getUrl(),
                            "Events: " + eventsStr,
                            "HTTPS",
                            "Created " + TimeFormatter.relativeTime(w.getCreatedAt()),
                            null,
                            "Delete",
                            null,
                            null,
                            () -> confirmDestructive("Delete Webhook",
                                    "Remove webhook endpoint " + w.getUrl() + "?",
                                    "Delete",
                                    () -> deleteWebhook(w.getId()))
                    ));
                }
                adapter.submitList(rows);
            });
        });
    }

    private void showCreateWebhookDialog() {
        DialogSimpleInputBinding db = DialogSimpleInputBinding.inflate(getLayoutInflater());
        db.tilSimple1.setHint("HTTPS Callback URL (https://...)");
        db.tilSimple2.setVisibility(View.VISIBLE);
        db.tilSimple2.setHint("Comma-separated events");
        db.etSimple2.setText("deployment.created,deployment.succeeded,deployment.error");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Create Vercel Webhook")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Create", (d, w) -> {
                    String url = db.etSimple1.getText() != null ? db.etSimple1.getText().toString().trim() : "";
                    String eventsRaw = db.etSimple2.getText() != null ? db.etSimple2.getText().toString().trim() : "";
                    if (!InputValidator.isValidHttpsUrl(url)) {
                        showToast("Enter a valid https:// webhook URL.");
                        return;
                    }
                    List<String> events = new ArrayList<>();
                    for (String part : eventsRaw.split(",")) {
                        if (!part.trim().isEmpty()) events.add(part.trim());
                    }
                    if (events.isEmpty()) events.add("deployment.succeeded");

                    VercelProject sel = sessionVm.getSelectedProject().getValue();
                    List<String> projectIds = sel != null ? Collections.singletonList(sel.getId()) : null;

                    container.ioExecutor.execute(() -> {
                        ApiResult<InfraModels.WebhookItem> res = container.infraToolsRepository.createWebhook(url, events, projectIds);
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                showToast("Webhook registered.");
                                loadWebhooks();
                            } else {
                                showToast(res.getErrorMessage());
                            }
                        });
                    });
                })
                .show();
    }

    private void deleteWebhook(String id) {
        container.ioExecutor.execute(() -> {
            ApiResult<Void> res = container.infraToolsRepository.deleteWebhook(id);
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                if (res.isSuccess()) {
                    showToast("Webhook deleted.");
                    loadWebhooks();
                } else {
                    showToast(res.getErrorMessage());
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
