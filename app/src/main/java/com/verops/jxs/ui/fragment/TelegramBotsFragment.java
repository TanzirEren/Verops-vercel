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
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.TelegramModels;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TelegramBotsFragment extends BaseVeropsFragment {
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
        binding.tvListNotice.setText(getString(R.string.telegram_webhook_architecture_notice));
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("New Bot Deployment Wizard");
        binding.btnListNoticeAction.setOnClickListener(v -> navigateTo(R.id.nav_telegram_wizard));

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Deploy new Telegram webhook bot");
        binding.fabListAdd.setOnClickListener(v -> navigateTo(R.id.nav_telegram_wizard));

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(() -> {
            binding.swipeList.setRefreshing(false);
            renderBots();
        });

        renderBots();
    }

    private void renderBots() {
        List<TelegramModels.TelegramBotConfig> bots = container.telegramBotRepository.getSavedBots();
        if (bots.isEmpty()) {
            adapter.submitList(null);
            showEmptyState(binding.listStatePanel, "No Telegram Webhook Bots Yet",
                    "Tap + to validate a @BotFather token, deploy a stateless api/webhook.js handler to Vercel, and register its HTTPS webhook.",
                    this::renderBots);
            return;
        }
        hideStatePanel(binding.listStatePanel);
        List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
        for (TelegramModels.TelegramBotConfig b : bots) {
            rows.add(new GenericRowAdapter.RowItem(
                    b.getId(),
                    R.drawable.ic_telegram,
                    b.getName() + " (@" + b.getBotUsername() + ")",
                    "Project: " + b.getProjectName() + "\nWebhook: " + b.getWebhookUrl(),
                    b.getLastStatus() != null ? b.getLastStatus() : "READY",
                    "Updated " + TimeFormatter.relativeTime(b.getUpdatedAt()),
                    "Inspect Webhook",
                    "Disconnect / Remove",
                    () -> inspectWebhook(b),
                    () -> inspectWebhook(b),
                    () -> confirmDeleteBot(b)
            ));
        }
        adapter.submitList(rows);
    }

    private void inspectWebhook(TelegramModels.TelegramBotConfig bot) {
        showToast("Querying Telegram getWebhookInfo...");
        container.ioExecutor.execute(() -> {
            ApiResult<TelegramModels.TelegramWebhookInfo> res = container.telegramBotRepository.getWebhookInfo(bot.getId());
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                if (!res.isSuccess() || res.getData() == null) {
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Webhook Diagnostics")
                            .setMessage("Failed to fetch getWebhookInfo:\n" + res.getErrorMessage()
                                    + "\n\nTroubleshooting:\n• Verify deployment finished building (READY).\n• Confirm TELEGRAM_BOT_TOKEN & TELEGRAM_WEBHOOK_SECRET exist in Vercel Env Vars.")
                            .setPositiveButton("Close", null)
                            .show();
                    return;
                }
                TelegramModels.TelegramWebhookInfo info = res.getData();
                String msg = "URL: " + (info.getUrl() != null && !info.getUrl().isEmpty() ? info.getUrl() : "(not set)")
                        + "\nPending updates: " + info.getPendingUpdateCount()
                        + "\nMax connections: " + info.getMaxConnections()
                        + "\nLast error: " + (info.getLastErrorMessage() != null ? info.getLastErrorMessage() : "None");
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("@" + bot.getBotUsername() + " Live Webhook Status")
                        .setMessage(msg)
                        .setNegativeButton("Close", null)
                        .setNeutralButton("Open Endpoint", (d, w) -> ExternalLinkHelper.openUrl(requireContext(), bot.getWebhookUrl()))
                        .setPositiveButton("Delete Webhook", (d, w) -> deleteWebhookOnly(bot))
                        .show();
            });
        });
    }

    private void deleteWebhookOnly(TelegramModels.TelegramBotConfig bot) {
        container.ioExecutor.execute(() -> {
            ApiResult<Boolean> res = container.telegramBotRepository.deleteWebhook(bot.getId());
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                showToast(res.isSuccess() ? "Telegram webhook unregistered." : res.getErrorMessage());
            });
        });
    }

    private void confirmDeleteBot(TelegramModels.TelegramBotConfig bot) {
        confirmDestructive(
                "Remove Bot from VEROPS",
                "Unregister Telegram webhook and remove @" + bot.getBotUsername() + " from encrypted Keystore storage? (Your Vercel project remains intact.)",
                "Remove",
                () -> container.ioExecutor.execute(() -> {
                    container.telegramBotRepository.deleteWebhook(bot.getId());
                    container.telegramBotRepository.removeSavedBot(bot.getId());
                    container.mainHandler.post(() -> {
                        if (!isAdded()) return;
                        showToast("Bot removed.");
                        renderBots();
                    });
                })
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
