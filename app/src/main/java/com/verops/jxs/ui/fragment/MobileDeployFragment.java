package com.verops.jxs.ui.fragment;

import android.net.Uri;
import android.view.View;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.InputValidator;
import com.verops.jxs.utility.SafDirectoryScanner;
import java.util.List;

public class MobileDeployFragment extends BaseDeployWorkflowFragment {
    private List<AppModels.LocalProjectFile> scannedFiles;

    private final ActivityResultLauncher<Uri> folderPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocumentTree(),
            uri -> {
                if (uri != null) scanSelectedFolder(uri);
            }
    );

    @Override
    protected void setupWorkflowSpecificUi() {
        binding.tvWfTitle.setText("Direct Mobile Folder Deployment");
        binding.tvWfSubtitle.setText("Pick a local project directory via Android Storage Access Framework. node_modules, .git, and .next are automatically ignored.");
        binding.btnWfPickSource.setText("Pick Project Folder");
        binding.btnWfPickSource.setOnClickListener(v -> folderPicker.launch(null));
        binding.btnWfExecute.setText("Upload Files & Deploy");
    }

    private void scanSelectedFolder(Uri treeUri) {
        binding.btnWfPickSource.setEnabled(false);
        binding.tvWfSelectedSummary.setVisibility(View.VISIBLE);
        binding.tvWfSelectedSummary.setText("Scanning folder & computing SHA-1 hashes...");

        container.ioExecutor.execute(() -> {
            try {
                List<AppModels.LocalProjectFile> files = SafDirectoryScanner.scanTree(requireContext(), treeUri);
                long bytes = 0;
                for (AppModels.LocalProjectFile f : files) bytes += f.getSize();
                long totalKb = Math.max(1, bytes / 1024);
                container.mainHandler.post(() -> {
                    if (!isAdded() || binding == null) return;
                    binding.btnWfPickSource.setEnabled(true);
                    scannedFiles = files;
                    binding.tvWfSelectedSummary.setText("Ready: " + files.size() + " files (" + totalKb + " KB) verified with SHA-1 digests.");
                });
            } catch (Exception e) {
                container.mainHandler.post(() -> {
                    if (!isAdded() || binding == null) return;
                    binding.btnWfPickSource.setEnabled(true);
                    scannedFiles = null;
                    binding.tvWfSelectedSummary.setText("Folder scan failed: " + e.getMessage());
                });
            }
        });
    }

    @Override
    protected void onExecuteWorkflow() {
        if (scannedFiles == null || scannedFiles.isEmpty()) {
            showToast("Pick a valid project folder first.");
            return;
        }
        AppModels.PreflightConfig cfg = collectPreflightConfig();
        if (!InputValidator.isValidProjectName(cfg.getProjectName())) {
            showToast("Enter a valid lowercase Vercel project name.");
            return;
        }

        binding.btnWfExecute.setEnabled(false);
        binding.pbWfUpload.setVisibility(View.VISIBLE);
        binding.pbWfUpload.setIndeterminate(false);
        binding.pbWfUpload.setMax(scannedFiles.size());
        binding.pbWfUpload.setProgress(0);
        binding.tvWfProgressStatus.setVisibility(View.VISIBLE);

        container.ioExecutor.execute(() -> {
            ApiResult<VercelDeployment> res = container.deploymentRepository.deployLocalFiles(
                    cfg.getProjectName(),
                    scannedFiles,
                    cfg,
                    (uploaded, total, currentFile) -> container.mainHandler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        binding.pbWfUpload.setProgress(uploaded);
                        binding.tvWfProgressStatus.setText("Uploading " + uploaded + "/" + total + ": " + currentFile);
                    })
            );
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.btnWfExecute.setEnabled(true);
                if (!res.isSuccess()) {
                    binding.tvWfProgressStatus.setText("Upload error: " + res.getErrorMessage());
                    showToast(res.getErrorMessage());
                    return;
                }
                navigateToLiveDeployment(res.getData());
            });
        });
    }
}
