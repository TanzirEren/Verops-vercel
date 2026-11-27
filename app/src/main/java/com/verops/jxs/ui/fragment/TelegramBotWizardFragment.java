package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.verops.jxs.R;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentTelegramWizardBinding;
import com.verops.jxs.model.TelegramModels;
import com.verops.jxs.utility.InputValidator;
import java.util.ArrayList;
import java.util.List;

public class TelegramBotWizardFragment extends BaseVeropsFragment {
    private FragmentTelegramWizardBinding binding;
    private List<TelegramModels.TelegramBotTemplate> templates;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentTelegramWizardBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        templates = container.telegramBotRepository.getTemplates();
        List<String> titles = new ArrayList<>();
        for (TelegramModels.TelegramBotTemplate t : templates) {
            titles.add(t.getTitle() + " (" + t.getCommandsSummary() + ")");
        }
        ArrayAdapter<String> spAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, titles);
        spAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spTgTemplate.setAdapter(spAdapter);

        binding.spTgTemplate.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                updatePreview(templates.get(position).getId());
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        updatePreview(templates.get(0).getId());

        binding.btnTgVerify.setOnClickListener(v -> verifyToken());
        binding.btnTgDeploy.setOnClickListener(v -> deployAndRegister());
    }

    private void updatePreview(String templateId) {
        if (binding == null) return;
        binding.tvTgTemplatePreview.setText(container.telegramBotRepository.generateWebhookHandlerSource(templateId));
    }

    private void verifyToken() {
        String token = binding.etTgToken.getText() != null ? binding.etTgToken.getText().toString().trim() : "";
        if (!InputValidator.isLikelyTelegramBotToken(token)) {
            showToast("Enter a valid @BotFather token (e.g. 123456789:ABCdef...).");
            return;
        }
        binding.btnTgVerify.setEnabled(false);
        binding.tvTgVerifyResult.setVisibility(View.VISIBLE);
        binding.tvTgVerifyResult.setText("Verifying with api.telegram.org/getMe...");

        container.ioExecutor.execute(() -> {
            ApiResult<TelegramModels.TelegramUser> res = container.telegramBotRepository.validateBotToken(token);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.btnTgVerify.setEnabled(true);
                if (!res.isSuccess() || res.getData() == null) {
                    binding.tvTgVerifyResult.setText("Verification failed: " + res.getErrorMessage());
                    return;
                }
                TelegramModels.TelegramUser u = res.getData();
                binding.tvTgVerifyResult.setText("Verified @" + u.getUsername() + " (" + u.getFirstName() + ", ID " + u.getId() + ")");
                if (binding.etTgProject.getText() == null || binding.etTgProject.getText().toString().trim().isEmpty()) {
                    String slug = (u.getUsername() != null ? u.getUsername() : "tg-webhook-bot")
                            .toLowerCase().replaceAll("[^a-z0-9-]", "-");
                    binding.etTgProject.setText(slug);
                }
            });
        });
    }

    private void deployAndRegister() {
        String label = binding.etTgLabel.getText() != null ? binding.etTgLabel.getText().toString().trim() : "VEROPS Bot";
        String token = binding.etTgToken.getText() != null ? binding.etTgToken.getText().toString().trim() : "";
        String project = binding.etTgProject.getText() != null ? binding.etTgProject.getText().toString().trim().toLowerCase() : "";

        if (!InputValidator.isLikelyTelegramBotToken(token)) {
            showToast("Enter a valid @BotFather bot token.");
            return;
        }
        if (!InputValidator.isValidProjectName(project)) {
            showToast("Enter a valid lowercase Vercel project name.");
            return;
        }
        int pos = binding.spTgTemplate.getSelectedItemPosition();
        String templateId = (pos >= 0 && pos < templates.size()) ? templates.get(pos).getId() : "command_router";

        binding.btnTgDeploy.setEnabled(false);
        binding.pbTgDeploy.setVisibility(View.VISIBLE);
        binding.tvTgStatus.setVisibility(View.VISIBLE);
        binding.tvTgStatus.setText("1/4 Validating token & generating webhook secret...");

        container.ioExecutor.execute(() -> {
            ApiResult<TelegramModels.TelegramBotConfig> res = container.telegramBotRepository.deployAndRegisterWebhookBot(
                    label.isEmpty() ? project : label,
                    token,
                    project,
                    templateId,
                    (uploaded, total, file) -> container.mainHandler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        binding.tvTgStatus.setText("Uploading " + uploaded + "/" + total + ": " + file);
                    })
            );
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.btnTgDeploy.setEnabled(true);
                binding.pbTgDeploy.setVisibility(View.GONE);
                if (!res.isSuccess() || res.getData() == null) {
                    binding.tvTgStatus.setText(res.getErrorMessage());
                    showToast(res.getErrorMessage());
                    return;
                }
                binding.tvTgStatus.setText("Webhook registered: " + res.getData().getWebhookUrl());
                showToast("Telegram bot deployed and webhook registered!");
                navigateTo(R.id.nav_telegram_bots);
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
