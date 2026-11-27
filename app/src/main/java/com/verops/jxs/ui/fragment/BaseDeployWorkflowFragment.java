package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.verops.jxs.R;
import com.verops.jxs.databinding.DialogEnvVarBinding;
import com.verops.jxs.databinding.FragmentDeployWorkflowBinding;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.EnvVariable;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.InputValidator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public abstract class BaseDeployWorkflowFragment extends BaseVeropsFragment {
    protected static final List<String> FRAMEWORKS = Arrays.asList(
            "auto", "nextjs", "vite", "remix", "astro", "nuxtjs", "sveltekit", "gatsby", "other"
    );

    protected FragmentDeployWorkflowBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentDeployWorkflowBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ArrayAdapter<String> fwAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, FRAMEWORKS);
        fwAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spWfFramework.setAdapter(fwAdapter);

        AppModels.PreflightConfig preflight = sessionVm.getPendingPreflight();
        if (preflight.getProjectName() != null && !preflight.getProjectName().isEmpty()) {
            binding.etWfProjectName.setText(preflight.getProjectName());
        } else {
            VercelProject sel = sessionVm.getSelectedProject().getValue();
            if (sel != null && sel.getName() != null) {
                binding.etWfProjectName.setText(sel.getName());
            }
        }
        if (preflight.getFramework() != null) {
            int idx = FRAMEWORKS.indexOf(preflight.getFramework());
            if (idx >= 0) binding.spWfFramework.setSelection(idx);
        }
        if (preflight.getRootDirectory() != null) binding.etWfRootDir.setText(preflight.getRootDirectory());
        if (preflight.getBuildCommand() != null) binding.etWfBuildCmd.setText(preflight.getBuildCommand());
        if (preflight.getOutputDirectory() != null) binding.etWfOutputDir.setText(preflight.getOutputDirectory());
        if (preflight.getInstallCommand() != null) binding.etWfInstallCmd.setText(preflight.getInstallCommand());

        if ("preview".equalsIgnoreCase(preflight.getTarget())) {
            binding.rbTargetPreview.setChecked(true);
        } else {
            binding.rbTargetProd.setChecked(true);
        }

        updateEnvCountLabel();
        binding.btnWfAddEnv.setOnClickListener(v -> showPreflightEnvDialog());
        binding.btnWfExecute.setOnClickListener(v -> onExecuteWorkflow());

        setupWorkflowSpecificUi();
    }

    protected abstract void setupWorkflowSpecificUi();

    protected abstract void onExecuteWorkflow();

    protected AppModels.PreflightConfig collectPreflightConfig() {
        AppModels.PreflightConfig cfg = sessionVm.getPendingPreflight();
        String name = binding.etWfProjectName.getText() != null ? binding.etWfProjectName.getText().toString().trim().toLowerCase() : "";
        cfg.setProjectName(name);
        String fw = (String) binding.spWfFramework.getSelectedItem();
        cfg.setFramework("auto".equals(fw) ? null : fw);
        cfg.setRootDirectory(textOrNull(binding.etWfRootDir));
        cfg.setBuildCommand(textOrNull(binding.etWfBuildCmd));
        cfg.setOutputDirectory(textOrNull(binding.etWfOutputDir));
        cfg.setInstallCommand(textOrNull(binding.etWfInstallCmd));
        cfg.setTarget(binding.rbTargetPreview.isChecked() ? "preview" : "production");
        return cfg;
    }

    protected String textOrNull(com.google.android.material.textfield.TextInputEditText et) {
        if (et.getText() == null) return null;
        String t = et.getText().toString().trim();
        return t.isEmpty() ? null : t;
    }

    protected void updateEnvCountLabel() {
        if (binding == null) return;
        int count = sessionVm.getPendingPreflight().getPendingEnvVars().size();
        binding.tvWfEnvCount.setText(count + " preflight variable(s) queued for upload before build.");
    }

    private void showPreflightEnvDialog() {
        DialogEnvVarBinding db = DialogEnvVarBinding.inflate(getLayoutInflater());
        db.tvEnvDialogNotice.setText("Queued for preflight upload to Vercel before the deployment starts.");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Preflight Environment Variable")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Queue Variable", (d, w) -> {
                    String key = db.etEnvKey.getText() != null ? db.etEnvKey.getText().toString().trim() : "";
                    String val = db.etEnvValue.getText() != null ? db.etEnvValue.getText().toString() : "";
                    String branch = db.etEnvBranch.getText() != null ? db.etEnvBranch.getText().toString().trim() : null;
                    if (!InputValidator.isValidEnvKey(key)) {
                        showToast("Invalid env key.");
                        return;
                    }
                    if (val.isEmpty()) {
                        showToast("Value cannot be empty.");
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
                    sessionVm.getPendingPreflight().getPendingEnvVars()
                            .add(new EnvVariable.UpsertEnvRequest(key, val, type, targets, branch));
                    updateEnvCountLabel();
                })
                .show();
    }

    protected void navigateToLiveDeployment(VercelDeployment deployment) {
        if (deployment != null) {
            sessionVm.setSelectedDeployment(deployment);
            sessionVm.resetPendingPreflight();
            navigateTo(R.id.nav_live_build);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
