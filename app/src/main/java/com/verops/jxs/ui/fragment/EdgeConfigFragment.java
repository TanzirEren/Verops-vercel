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
import com.verops.jxs.model.EdgeConfigModels;
import com.verops.jxs.utility.InputValidator;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class EdgeConfigFragment extends BaseVeropsFragment {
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
        binding.tvListNotice.setText("Create and manage ultra-low-latency Edge Config key-value stores across your Vercel account or team.");

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Create Edge Config Store");
        binding.fabListAdd.setOnClickListener(v -> showCreateStoreDialog());

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadStores);

        loadStores();
    }

    private void loadStores() {
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<EdgeConfigModels.EdgeConfigStore>> res = container.infraToolsRepository.fetchEdgeConfigs();
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    adapter.submitList(null);
                    showErrorState(binding.listStatePanel, res, this::loadStores);
                    return;
                }
                List<EdgeConfigModels.EdgeConfigStore> stores = res.getData();
                if (stores == null || stores.isEmpty()) {
                    adapter.submitList(null);
                    showEmptyState(binding.listStatePanel, "No Edge Config Stores",
                            "Tap + to create an Edge Config store for feature flags or dynamic routing.", this::loadStores);
                    return;
                }
                hideStatePanel(binding.listStatePanel);
                List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
                for (EdgeConfigModels.EdgeConfigStore s : stores) {
                    rows.add(new GenericRowAdapter.RowItem(
                            s.getId(),
                            R.drawable.ic_edge_config,
                            s.getSlug(),
                            "ID: " + s.getId() + " · " + s.getItemCount() + " items",
                            "ACTIVE",
                            "Updated " + TimeFormatter.relativeTime(s.getUpdatedAt()),
                            "Inspect Items",
                            "Upsert Key",
                            () -> openItemsDialog(s),
                            () -> openItemsDialog(s),
                            () -> showUpsertItemDialog(s)
                    ));
                }
                adapter.submitList(rows);
            });
        });
    }

    private void showCreateStoreDialog() {
        DialogSimpleInputBinding db = DialogSimpleInputBinding.inflate(getLayoutInflater());
        db.tilSimple1.setHint("Edge Config Slug (lowercase, hyphens)");
        db.etSimple1.setText("feature-flags");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Create Edge Config Store")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Create", (d, w) -> {
                    String slug = db.etSimple1.getText() != null ? db.etSimple1.getText().toString().trim().toLowerCase() : "";
                    if (!InputValidator.isValidProjectName(slug)) {
                        showToast("Invalid Edge Config slug.");
                        return;
                    }
                    container.ioExecutor.execute(() -> {
                        ApiResult<EdgeConfigModels.EdgeConfigStore> res = container.infraToolsRepository.createEdgeConfig(slug);
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                showToast("Edge Config store created.");
                                loadStores();
                            } else {
                                showToast(res.getErrorMessage());
                            }
                        });
                    });
                })
                .show();
    }

    private void openItemsDialog(EdgeConfigModels.EdgeConfigStore store) {
        container.ioExecutor.execute(() -> {
            ApiResult<List<EdgeConfigModels.EdgeConfigItem>> res = container.infraToolsRepository.fetchEdgeConfigItems(store.getId());
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                if (!res.isSuccess()) {
                    showToast(res.getErrorMessage());
                    return;
                }
                List<EdgeConfigModels.EdgeConfigItem> items = res.getData();
                StringBuilder sb = new StringBuilder();
                if (items == null || items.isEmpty()) {
                    sb.append("No key/value items stored yet.");
                } else {
                    for (EdgeConfigModels.EdgeConfigItem item : items) {
                        sb.append(item.getKey()).append(" = ").append(item.getValueString()).append("\n");
                    }
                }
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Edge Config: " + store.getSlug())
                        .setMessage(sb.toString().trim())
                        .setNegativeButton("Close", null)
                        .setPositiveButton("Upsert Item", (d, w) -> showUpsertItemDialog(store))
                        .show();
            });
        });
    }

    private void showUpsertItemDialog(EdgeConfigModels.EdgeConfigStore store) {
        DialogSimpleInputBinding db = DialogSimpleInputBinding.inflate(getLayoutInflater());
        db.tilSimple1.setHint("Key (e.g. maintenance_mode)");
        db.tilSimple2.setVisibility(View.VISIBLE);
        db.tilSimple2.setHint("Value (string)");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Upsert Edge Config Item")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Save", (d, w) -> {
                    String key = db.etSimple1.getText() != null ? db.etSimple1.getText().toString().trim() : "";
                    String val = db.etSimple2.getText() != null ? db.etSimple2.getText().toString() : "";
                    if (key.isEmpty()) {
                        showToast("Enter a valid key.");
                        return;
                    }
                    container.ioExecutor.execute(() -> {
                        ApiResult<Void> res = container.infraToolsRepository.upsertEdgeConfigItem(store.getId(), key, val);
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                showToast("Edge Config item updated.");
                                loadStores();
                            } else {
                                showToast(res.getErrorMessage());
                            }
                        });
                    });
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
