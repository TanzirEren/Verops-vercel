package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.verops.jxs.R;
import com.verops.jxs.adapter.EnvVarAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.DialogEnvVarBinding;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.EnvVariable;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.InputValidator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class EnvVarsFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private EnvVarAdapter adapter;
    private final List<EnvVariable> allEnvs = new ArrayList<>();
    private String targetFilter = "all";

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
        binding.tvListNotice.setText(getString(R.string.env_redeploy_notice) + "\n\n" + getString(R.string.env_secret_mask_notice));
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Trigger Redeploy");
        binding.btnListNoticeAction.setOnClickListener(v -> {
            VercelProject p = sessionVm.getSelectedProject().getValue();
            if (p != null && p.getPrimaryDeployment() != null) {
                sessionVm.setSelectedDeployment(p.getPrimaryDeployment());
                navigateTo(R.id.nav_redeploy);
            } else {
                showToast("No existing deployment to refresh.");
            }
        });

        binding.hsvFilterChips.setVisibility(View.VISIBLE);
        for (String t : Arrays.asList("all", "production", "preview", "development")) {
            Chip chip = new Chip(requireContext());
            chip.setText(t.toUpperCase());
            chip.setCheckable(true);
            chip.setChecked("all".equals(t));
            chip.setOnClickListener(v -> {
                targetFilter = t;
                applyFilter();
            });
            binding.chipGroupFilters.addView(chip);
        }

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Add environment variable");
        binding.fabListAdd.setOnClickListener(v -> showEnvEditorDialog(null));

        adapter = new EnvVarAdapter(new EnvVarAdapter.Listener() {
            @Override public void onEdit(EnvVariable env) { showEnvEditorDialog(env); }
            @Override public void onDelete(EnvVariable env) {
                confirmDestructive("Delete Environment Variable",
                        "Delete '" + env.getKey() + "' from project environment configuration?",
                        "Delete",
                        () -> deleteEnv(env.getId()));
            }
        });
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadEnvs);

        loadEnvs();
    }

    private void loadEnvs() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null || binding == null) return;
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<EnvVariable>> res = container.envVarRepository.fetchEnvVars(p.getId());
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    allEnvs.clear();
                    adapter.submitList(null);
                    showErrorState(binding.listStatePanel, res, this::loadEnvs);
                    return;
                }
                allEnvs.clear();
                if (res.getData() != null) allEnvs.addAll(res.getData());
                applyFilter();
            });
        });
    }

    private void applyFilter() {
        List<EnvVariable> filtered = new ArrayList<>();
        for (EnvVariable e : allEnvs) {
            if ("all".equals(targetFilter) || (e.getTarget() != null && e.getTarget().contains(targetFilter))) {
                filtered.add(e);
            }
        }
        adapter.submitList(filtered);
        if (filtered.isEmpty()) {
            showEmptyState(binding.listStatePanel, "No Environment Variables",
                    "Tap + to add environment secrets for Production, Preview, or Development.", this::loadEnvs);
        } else {
            hideStatePanel(binding.listStatePanel);
        }
    }

    private void showEnvEditorDialog(@Nullable EnvVariable existing) {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) return;

        DialogEnvVarBinding db = DialogEnvVarBinding.inflate(getLayoutInflater());
        boolean isEdit = existing != null;
        if (isEdit) {
            db.etEnvKey.setText(existing.getKey());
            db.etEnvKey.setEnabled(false);
            if (!existing.isSensitiveOrMasked()) {
                db.etEnvValue.setText(existing.getValue());
            } else {
                db.etEnvValue.setHint("Enter new value to securely replace masked secret");
            }
            if (existing.getGitBranch() != null) db.etEnvBranch.setText(existing.getGitBranch());
            List<String> targets = existing.getTarget() != null ? existing.getTarget() : new ArrayList<>();
            db.cbEnvProd.setChecked(targets.contains("production"));
            db.cbEnvPreview.setChecked(targets.contains("preview"));
            db.cbEnvDev.setChecked(targets.contains("development"));
            db.swEnvSensitive.setChecked(!"plain".equalsIgnoreCase(existing.getType()));
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(isEdit ? "Replace Environment Variable" : "Add Environment Variable")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Save", (d, w) -> {
                    String key = db.etEnvKey.getText() != null ? db.etEnvKey.getText().toString().trim() : "";
                    String val = db.etEnvValue.getText() != null ? db.etEnvValue.getText().toString() : "";
                    String branch = db.etEnvBranch.getText() != null ? db.etEnvBranch.getText().toString().trim() : null;
                    if (!InputValidator.isValidEnvKey(key)) {
                        showToast("Invalid key. Use letters, digits, and underscores only.");
                        return;
                    }
                    if (val.isEmpty()) {
                        showToast("Enter a non-empty value.");
                        return;
                    }
                    List<String> targets = new ArrayList<>();
                    if (db.cbEnvProd.isChecked()) targets.add("production");
                    if (db.cbEnvPreview.isChecked()) targets.add("preview");
                    if (db.cbEnvDev.isChecked()) targets.add("development");
                    if (targets.isEmpty()) {
                        showToast("Select at least one target environment.");
                        return;
                    }
                    String type = db.swEnvSensitive.isChecked() ? "sensitive" : "encrypted";
                    EnvVariable.UpsertEnvRequest req = new EnvVariable.UpsertEnvRequest(key, val, type, targets, branch);

                    container.ioExecutor.execute(() -> {
                        ApiResult<?> res = isEdit
                                ? container.envVarRepository.updateEnvVar(p.getId(), existing.getId(), req)
                                : container.envVarRepository.createOrUpsertEnvVar(p.getId(), req);
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                showToast("Saved. Remember to redeploy to apply to active URLs.");
                                loadEnvs();
                            } else {
                                showToast(res.getErrorMessage());
                            }
                        });
                    });
                })
                .show();
    }

    private void deleteEnv(String envId) {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) return;
        container.ioExecutor.execute(() -> {
            ApiResult<Void> res = container.envVarRepository.deleteEnvVar(p.getId(), envId);
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                if (res.isSuccess()) {
                    showToast("Environment variable deleted.");
                    loadEnvs();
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
