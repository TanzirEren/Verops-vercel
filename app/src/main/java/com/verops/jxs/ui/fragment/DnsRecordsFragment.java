package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.verops.jxs.R;
import com.verops.jxs.adapter.GenericRowAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.DialogDnsRecordBinding;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.ProjectDomain;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DnsRecordsFragment extends BaseVeropsFragment {
    private FragmentListScreenBinding binding;
    private GenericRowAdapter adapter;
    private String domainName = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentListScreenBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getArguments() != null) {
            domainName = getArguments().getString("domain", "");
        }

        binding.cardListNotice.setVisibility(View.VISIBLE);
        binding.tvListNotice.setText("DNS Records for: " + domainName + "\nNote: Record management via API requires domains using Vercel Nameservers.");

        binding.fabListAdd.setVisibility(View.VISIBLE);
        binding.fabListAdd.setContentDescription("Add DNS record");
        binding.fabListAdd.setOnClickListener(v -> showCreateDnsDialog());

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadRecords);

        loadRecords();
    }

    private void loadRecords() {
        if (binding == null || domainName.isEmpty()) return;
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<ProjectDomain.DnsRecord>> res = container.domainRepository.fetchDnsRecords(domainName);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    showErrorState(binding.listStatePanel, res, this::loadRecords);
                    return;
                }
                List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
                if (res.getData() != null) {
                    for (ProjectDomain.DnsRecord r : res.getData()) {
                        rows.add(new GenericRowAdapter.RowItem(
                                r.getId(),
                                R.drawable.ic_dns,
                                (r.getName() != null && !r.getName().isEmpty() ? r.getName() : "@") + " · " + r.getType(),
                                "TTL: " + (r.getTtl() != null ? r.getTtl() : 60) + "s",
                                r.getType(),
                                r.getValue(),
                                null,
                                "Delete",
                                null,
                                null,
                                () -> confirmDestructive("Delete DNS Record",
                                        "Delete " + r.getType() + " record '" + r.getName() + "'?",
                                        "Delete",
                                        () -> deleteRecord(r.getId()))
                        ));
                    }
                }
                adapter.submitList(rows);
                if (rows.isEmpty()) {
                    showEmptyState(binding.listStatePanel, "No DNS Records",
                            "Tap + to create a DNS record for " + domainName, this::loadRecords);
                }
            });
        });
    }

    private void deleteRecord(String recordId) {
        container.ioExecutor.execute(() -> {
            ApiResult<Void> res = container.domainRepository.deleteDnsRecord(domainName, recordId);
            container.mainHandler.post(() -> {
                if (!isAdded()) return;
                if (res.isSuccess()) {
                    showToast("DNS record deleted.");
                    loadRecords();
                } else {
                    showToast(res.getErrorMessage());
                }
            });
        });
    }

    private void showCreateDnsDialog() {
        DialogDnsRecordBinding db = DialogDnsRecordBinding.inflate(getLayoutInflater());
        ArrayAdapter<String> spAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                Arrays.asList("A", "AAAA", "CNAME", "TXT", "MX"));
        db.spDnsType.setAdapter(spAdapter);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add DNS Record (" + domainName + ")")
                .setView(db.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Create", (d, w) -> {
                    String type = (String) db.spDnsType.getSelectedItem();
                    String name = db.etDnsName.getText() != null ? db.etDnsName.getText().toString().trim() : "";
                    String val = db.etDnsValue.getText() != null ? db.etDnsValue.getText().toString().trim() : "";
                    int ttl = 60;
                    try {
                        ttl = Integer.parseInt(db.etDnsTtl.getText() != null ? db.etDnsTtl.getText().toString().trim() : "60");
                    } catch (NumberFormatException ignored) {}
                    if (val.isEmpty()) {
                        showToast("Record value is required.");
                        return;
                    }
                    int finalTtl = ttl;
                    container.ioExecutor.execute(() -> {
                        ApiResult<ProjectDomain.DnsRecord> res = container.domainRepository.createDnsRecord(
                                domainName, name, type, val, finalTtl, "MX".equals(type) ? 10 : null);
                        container.mainHandler.post(() -> {
                            if (!isAdded()) return;
                            if (res.isSuccess()) {
                                showToast("DNS record created.");
                                loadRecords();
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
