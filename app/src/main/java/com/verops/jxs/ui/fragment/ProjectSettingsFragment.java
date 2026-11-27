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
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.DialogSimpleInputBinding;
import com.verops.jxs.databinding.FragmentProjectSettingsBinding;
import com.verops.jxs.model.VercelProject;
import java.util.Arrays;
import java.util.List;

public class ProjectSettingsFragment extends BaseVeropsFragment {
    private FragmentProjectSettingsBinding binding;
    private final List<String> frameworks = Arrays.asList("nextjs", "vite", "create-react-app", "astro", "nuxtjs", "svelte", "remix", "other");

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentProjectSettingsBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ArrayAdapter<String> fwAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, frameworks);
        binding.spPsFramework.setAdapter(fwAdapter);

        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p != null) {
            int idx = frameworks.indexOf(p.getFramework() != null ? p.getFramework() : "other");
            if (idx >= 0) binding.spPsFramework.setSelection(idx);
            binding.etPsNode.setText(p.getNodeVersion());
            binding.etPsBuild.setText(p.getBuildCommand());
            binding.etPsOutput.setText(p.getOutputDirectory());
            binding.etPsInstall.setText(p.getInstallCommand());
            binding.etPsRoot.setText(p.getRootDirectory());
        }

        binding.btnPsSave.setOnClickListener(v -> saveSettings());
        binding.btnPsDelete.setOnClickListener(v -> promptDeleteProject());
    }

    private void saveSettings() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) return;
        VercelProject.UpdateProjectRequest req = new VercelProject.UpdateProjectRequest();
        String fw = (String) binding.spPsFramework.getSelectedItem();
        req.setFramework("other".equals(fw) ? null : fw);
        req.setNodeVersion(textOf(binding.etPsNode));
        req.setBuildCommand(textOf(binding.etPsBuild));
        req.setOutputDirectory(textOf(binding.etPsOutput));
        req.setInstallCommand(textOf(binding.etPsInstall));
        req.setRootDirectory(textOf(binding.etPsRoot));

        binding.btnPsSave.setEnabled(false);
        container.ioExecutor.execute(() -> {
            ApiResult<VercelProject> res = container.projectRepository.updateProject(p.getId(), req);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.btnPsSave.setEnabled(true);
                if (res.isSuccess()) {
                    sessionVm.setSelectedProject(res.getData());
                    showToast("Project settings saved. Trigger a redeploy to apply build changes.");
                } else {
                    showToast(res.getErrorMessage());
                }
            });
        });
    }

    private void promptDeleteProject() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) return;
        DialogSimpleInputBinding db = DialogSimpleInputBinding.inflate(getLayoutInflater());
        db.tvSimpleHelper.setVisibility(View.VISIBLE);
        db.tvSimpleHelper.setText("Type '" + p.getName() + "' to permanently delete this Vercel project.");
        db.tilSimple1.setHint("Confirm project name");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete Project")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Delete Permanently", (d, w) -> {
                    String typed = textOf(db.etSimple1);
                    if (!p.getName().equals(typed)) {
                        showToast("Project name did not match. Deletion canceled.");
                        return;
                    }
                    container.ioExecutor.execute(() -> {
                        ApiResult<Void> res = container.projectRepository.deleteProject(p.getId());
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                showToast("Project deleted.");
                                nav().popBackStack(R.id.nav_projects, false);
                            } else {
                                showToast(res.getErrorMessage());
                            }
                        });
                    });
                })
                .show();
    }

    private String textOf(android.widget.EditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
