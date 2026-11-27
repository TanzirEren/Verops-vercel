package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.verops.jxs.R;
import com.verops.jxs.adapter.GenericRowAdapter;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentListScreenBinding;
import com.verops.jxs.model.InfraModels;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ActivityHistoryFragment extends BaseVeropsFragment {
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

        adapter = new GenericRowAdapter();
        binding.rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvList.setAdapter(adapter);
        binding.swipeList.setOnRefreshListener(this::loadEvents);

        loadEvents();
    }

    private void loadEvents() {
        VercelProject p = sessionVm.getSelectedProject().getValue();
        String projectId = p != null ? p.getId() : null;
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<InfraModels.ActivityEvent>> res = container.projectRepository.fetchActivity(projectId);
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);
                if (!res.isSuccess()) {
                    adapter.submitList(null);
                    showErrorState(binding.listStatePanel, res, this::loadEvents);
                    return;
                }
                List<InfraModels.ActivityEvent> events = res.getData();
                if (events == null || events.isEmpty()) {
                    adapter.submitList(null);
                    showEmptyState(binding.listStatePanel, "No Recent Activity",
                            "Team and project audit events from Vercel will appear here.", this::loadEvents);
                    return;
                }
                hideStatePanel(binding.listStatePanel);
                List<GenericRowAdapter.RowItem> rows = new ArrayList<>();
                for (int i = 0; i < events.size(); i++) {
                    InfraModels.ActivityEvent ev = events.get(i);
                    String actor = ev.getPrincipal() != null && ev.getPrincipal().getUsername() != null
                            ? "@" + ev.getPrincipal().getUsername() : "System";
                    rows.add(new GenericRowAdapter.RowItem(
                            ev.getId() != null ? ev.getId() : "ev_" + i,
                            R.drawable.ic_deployments,
                            ev.getText() != null && !ev.getText().isEmpty() ? ev.getText() : ev.getType(),
                            "Actor: " + actor + " · Type: " + ev.getType(),
                            "AUDIT",
                            TimeFormatter.relativeTime(ev.getCreatedAt()),
                            null, null, null, null, null
                    ));
                }
                adapter.submitList(rows);
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
