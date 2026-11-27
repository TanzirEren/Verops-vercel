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
import com.verops.jxs.databinding.DialogAddDomainBinding;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.ProjectDomain;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.InputValidator;
import java.util.ArrayList;
import java.util.List;

public class DomainsFragment extends BaseVeropsFragment {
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
        binding.tvListNotice.setText("Add existing custom domains, inspect DNS verification requirements, and manage Vercel DNS records. Domain purchases/transfers open in Vercel Dashboard.");
        binding.btnListNoticeAction.setVisibility(View.VISIBLE);
        binding.btnListNoticeAction.setText("Vercel Domains Dashboard");
        binding.btnListNoticeAction.setOnClickListener(v ->
                ExternalLinkHelper.openUrl(requireContext(), "https://vercel.com/dashboard/domains"));

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Add existing domain");
        binding.fabListAdd.setOnClickListener(v -> showAddDomainDialog());

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadDomains);

        loadDomains();
    }

    private void loadDomains() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null || binding == null) return;
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);

        container.ioExecutor.execute(() -> {
            ApiResult<List<ProjectDomain>> res = container.domainRepository.fetchProjectDomains(p.getId());
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    showErrorState(binding.listStatePanel, res, this::loadDomains);
                    return;
                }
                List<ProjectDomain> domains = res.getData();
                List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
                if (domains != null) {
                    for (ProjectDomain d : domains) {
                        StringBuilder detail = new StringBuilder();
                        if (d.getRedirect() != null && !d.getRedirect().isEmpty()) {
                            detail.append("Redirects to: ").append(d.getRedirect()).append("\n");
                        }
                        if (!d.isVerified() && d.getVerification() != null && !d.getVerification().isEmpty()) {
                            ProjectDomain.VerificationRecord vr = d.getVerification().get(0);
                            detail.append("Required ").append(vr.getType()).append(": ")
                                    .append(vr.getDomain()).append(" -> ").append(vr.getValue());
                        } else if (!d.isVerified()) {
                            detail.append("Point A record to 76.76.21.21 or CNAME to cname.vercel-dns.com");
                        }
                        rows.add(new GenericRowAdapter.RowItem(
                                d.getName(),
                                R.drawable.ic_domain,
                                d.getName(),
                                "Apex: " + (d.getApexName() != null ? d.getApexName() : d.getName()),
                                d.isVerified() ? "VERIFIED" : "PENDING",
                                detail.toString(),
                                d.isVerified() ? "DNS Records" : "Verify DNS",
                                "Remove",
                                () -> inspectDomainConfig(d),
                                () -> {
                                    if (d.isVerified()) {
                                        Bundle args = new Bundle();
                                        args.putString("domain", d.getApexName() != null ? d.getApexName() : d.getName());
                                        navigateTo(R.id.nav_dns_records, args);
                                    } else {
                                        verifyDomain(d.getName());
                                    }
                                },
                                () -> confirmDestructive("Remove Domain",
                                        "Detach '" + d.getName() + "' from " + p.getName() + "?",
                                        "Remove",
                                        () -> removeDomain(d.getName()))
                        ));
                    }
                }
                adapter.submitList(rows);
                if (rows.isEmpty()) {
                    showEmptyState(binding.listStatePanel, "No Custom Domains",
                            "Tap + to attach an existing domain to this project.", this::loadDomains);
                }
            });
        });
    }

    private void inspectDomainConfig(ProjectDomain d) {
        container.ioExecutor.execute(() -> {
            ApiResult<ProjectDomain.DomainConfig> res = container.domainRepository.fetchDomainConfig(d.getName());
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                String msg;
                if (res.isSuccess() && res.getData() != null) {
                    ProjectDomain.DomainConfig cfg = res.getData();
                    msg = "Configured By: " + cfg.getConfiguredBy()
                            + "\nMisconfigured: " + cfg.isMisconfigured()
                            + "\nRecommended A: 76.76.21.21\nRecommended CNAME: cname.vercel-dns.com";
                } else {
                    msg = res.getErrorMessage();
                }
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Domain Diagnostics: " + d.getName())
                        .setMessage(msg)
                        .setPositiveButton("DNS Records", (di, w) -> {
                            Bundle args = new Bundle();
                            args.putString("domain", d.getApexName() != null ? d.getApexName() : d.getName());
                            navigateTo(R.id.nav_dns_records, args);
                        })
                        .setNegativeButton("Close", null)
                        .show();
            });
        });
    }

    private void verifyDomain(String domain) {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) return;
        container.ioExecutor.execute(() -> {
            ApiResult<ProjectDomain> res = container.domainRepository.verifyDomain(p.getId(), domain);
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                if (res.isSuccess()) {
                    showToast(res.getData().isVerified() ? "Domain verified!" : "Verification still pending DNS propagation.");
                    loadDomains();
                } else {
                    showToast(res.getErrorMessage());
                }
            });
        });
    }

    private void removeDomain(String domain) {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) return;
        container.ioExecutor.execute(() -> {
            ApiResult<Void> res = container.domainRepository.removeDomain(p.getId(), domain);
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                if (res.isSuccess()) {
                    showToast("Domain removed.");
                    loadDomains();
                } else {
                    showToast(res.getErrorMessage());
                }
            });
        });
    }

    private void showAddDomainDialog() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        if (p == null) return;
        DialogAddDomainBinding db = DialogAddDomainBinding.inflate(getLayoutInflater());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Existing Domain")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Add Domain", (d, w) -> {
                    String name = db.etDomainName.getText() != null ? db.etDomainName.getText().toString().trim() : "";
                    String branch = db.etDomainBranch.getText() != null ? db.etDomainBranch.getText().toString().trim() : "";
                    String redirect = db.etDomainRedirect.getText() != null ? db.etDomainRedirect.getText().toString().trim() : "";
                    if (!InputValidator.isValidDomain(name)) {
                        showToast("Enter a valid domain name (e.g. app.example.com).");
                        return;
                    }
                    container.ioExecutor.execute(() -> {
                        ApiResult<ProjectDomain> res = container.domainRepository.addDomain(
                                p.getId(), name,
                                branch.isEmpty() ? null : branch,
                                redirect.isEmpty() ? null : redirect);
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                showToast("Added " + name);
                                loadDomains();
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
