package com.verops.jxs.ui.fragment;

import android.net.Uri;
import android.view.View;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.verops.jxs.R;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.InputValidator;
import com.verops.jxs.utility.ZipProjectExtractor;
import java.util.List;

public class ZipDeployFragment extends BaseDeployWorkflowFragment {
    private List<AppModels.LocalProjectFile> extractedFiles;

    private final ActivityResultLauncher<String[]> zipPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) extractZip(uri);
            }
    );

    @Override
    protected void setupWorkflowSpecificUi() {
        binding.tvWfTitle.setText("ZIP Archive Project Deployment");
        binding.tvWfSubtitle.setText("Select a .zip project archive. VEROPS validates against path traversal, extracts files safely in memory, hashes with SHA-1, and uploads to Vercel.");
        binding.btnWfPickSource.setIconResource(R.drawable.ic_zip);
        binding.btnWfPickSource.setText("Select ZIP Archive");
        binding.btnWfPickSource.setOnClickListener(v ->
                zipPicker.launch(new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"}));
        binding.btnWfExecute.setText("Extract, Upload & Deploy");
    }

    private void extractZip(Uri zipUri) {
        binding.btnWfPickSource.setEnabled(false);
        binding.tvWfSelectedSummary.setVisibility(View.VISIBLE);
        binding.tvWfSelectedSummary.setText("Validating and extracting ZIP archive...");

        container.ioExecutor.execute(() -> {
            try {
                List<AppModels.LocalProjectFile> files = ZipProjectExtractor.extractFromUri(requireContext().getContentResolver(), zipUri);
                long bytes = 0;
                for (AppModels.LocalProjectFile f : files) bytes += f.getSize();
                long kb = Math.max(1, bytes / 1024);
                container.mainHandler.post(() -> {
                    if (!isAdded() || binding == null) return;
                    binding.btnWfPickSource.setEnabled(true);
                    extractedFiles = files;
                    binding.tvWfSelectedSummary.setText("ZIP Verified: " + files.size() + " files (" + kb + " KB) ready for /v2/files upload.");
                });
            } catch (Exception e) {
                container.mainHandler.post(() -> {
                    if (!isAdded() || binding == null) return;
                    binding.btnWfPickSource.setEnabled(true);
                    extractedFiles = null;
                    binding.tvWfSelectedSummary.setText("ZIP extraction error: " + e.getMessage());
                });
            }
        });
    }

    @Override
    protected void onExecuteWorkflow() {
        if (extractedFiles == null || extractedFiles.isEmpty()) {
            showToast("Select a valid ZIP archive first.");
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
        binding.pbWfUpload.setMax(extractedFiles.size());
        binding.pbWfUpload.setProgress(0);
        binding.tvWfProgressStatus.setVisibility(View.VISIBLE);

        container.ioExecutor.execute(() -> {
            ApiResult<VercelDeployment> res = container.deploymentRepository.deployLocalFiles(
                    cfg.getProjectName(),
                    extractedFiles,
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
                    binding.tvWfProgressStatus.setText("Deploy failed: " + res.getErrorMessage());
                    showToast(res.getErrorMessage());
                    return;
                }
                navigateToLiveDeployment(res.getData());
            });
        });
    }
}
