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
import com.verops.jxs.databinding.DialogAddAccountBinding;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.InputValidator;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AccountManagerFragment extends BaseVeropsFragment {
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
        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Add Vercel account");
        binding.fabListAdd.setOnClickListener(v -> showAddAccountDialog());

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::refreshAccounts);

        refreshAccounts();
    }

    private void refreshAccounts() {
        if (binding == null) return;
        binding.swipeList.setRefreshing(false);
        List<VercelAccount> accounts = container.accountRepository.getSavedAccounts();
        VercelAccount active = container.accountRepository.getActiveAccount();

        List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
        for (VercelAccount acc : accounts) {
            boolean isActive = active != null && acc.getId().equals(active.getId());
            String badge = isActive ? "ACTIVE" : acc.getConnectionStatus();
            String sub = "@" + acc.getUsername() + " · " + acc.getDisplayScope();
            String detail = "Verified " + TimeFormatter.relativeTime(acc.getLastVerifiedAt())
                    + (acc.isDemo() ? " · Sample Demo Mode" : " · Keystore Encrypted");

            rows.add(new GenericRowAdapter.RowItem(
                    acc.getId(),
                    R.drawable.ic_account,
                    acc.getLabel(),
                    sub,
                    badge,
                    detail,
                    isActive ? "Verify" : "Switch",
                    acc.isDemo() ? null : "Remove",
                    () -> {
                        if (!isActive) {
                            container.accountRepository.switchActiveAccount(acc.getId());
                            sessionVm.refreshSession();
                            refreshAccounts();
                            showToast("Switched to " + acc.getLabel());
                        }
                    },
                    () -> {
                        if (isActive) {
                            verifyCurrentAccount();
                        } else {
                            container.accountRepository.switchActiveAccount(acc.getId());
                            sessionVm.refreshSession();
                            refreshAccounts();
                            showToast("Switched to " + acc.getLabel());
                        }
                    },
                    acc.isDemo() ? null : () -> confirmDestructive(
                            "Remove Account",
                            "Remove '" + acc.getLabel() + "' and erase its Keystore-encrypted token from this device?",
                            "Remove",
                            () -> {
                                container.accountRepository.removeAccount(acc.getId());
                                sessionVm.refreshSession();
                                refreshAccounts();
                            }
                    )
            ));
        }
        adapter.submitList(rows);
        if (rows.isEmpty()) {
            showEmptyState(binding.listStatePanel, "No Accounts Saved",
                    "Tap + to connect a Vercel Personal Access Token.", this::refreshAccounts);
        } else {
            hideStatePanel(binding.listStatePanel);
        }
    }

    private void verifyCurrentAccount() {
        showToast("Verifying token against Vercel API...");
        container.ioExecutor.execute(() -> {
            ApiResult<?> res = container.accountRepository.verifyActiveConnection();
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                if (res.isSuccess()) {
                    showToast("Connection verified.");
                } else {
                    showToast(res.getErrorMessage());
                }
                refreshAccounts();
            });
        });
    }

    private void showAddAccountDialog() {
        DialogAddAccountBinding db = DialogAddAccountBinding.inflate(getLayoutInflater());
        db.btnDialogOpenTokens.setOnClickListener(v ->
                ExternalLinkHelper.openUrl(requireContext(), "https://vercel.com/account/tokens"));

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Vercel Account")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Validate & Save", (d, w) -> {
                    String label = db.etDialogAccountLabel.getText() != null
                            ? db.etDialogAccountLabel.getText().toString().trim() : "";
                    String token = db.etDialogPatToken.getText() != null
                            ? db.etDialogPatToken.getText().toString().trim() : "";
                    if (!InputValidator.isLikelyVercelToken(token)) {
                        showToast("Invalid token format.");
                        return;
                    }
                    showToast("Validating token...");
                    container.ioExecutor.execute(() -> {
                        ApiResult<VercelAccount> res = container.accountRepository.validateAndSaveAccount(label, token);
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                sessionVm.refreshSession();
                                refreshAccounts();
                                showToast("Connected " + res.getData().getLabel());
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
