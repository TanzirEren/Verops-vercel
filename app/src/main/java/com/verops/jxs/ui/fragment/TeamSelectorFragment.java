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
import com.verops.jxs.model.VercelTeam;
import java.util.ArrayList;
import java.util.List;

public class TeamSelectorFragment extends BaseVeropsFragment {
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
        binding.swipeList.setOnRefreshListener(this::loadTeams);
        loadTeams();
    }

    private void loadTeams() {
        if (binding == null) return;
        binding.listSkeleton.skeletonContainer.setVisibility(View.VISIBLE);
        hideStatePanel(binding.listStatePanel);
        container.ioExecutor.execute(() -> {
            ApiResult<List<VercelTeam>> res = container.accountRepository.fetchTeams();
            container.mainHandler.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.swipeList.setRefreshing(false);
                binding.listSkeleton.skeletonContainer.setVisibility(View.GONE);

                if (!res.isSuccess()) {
                    showErrorState(binding.listStatePanel, res, this::loadTeams);
                    return;
                }

                String currentTeamId = container.accountRepository.getActiveTeamId();
                List<GenericRowAdapter.RowItem> rows = new ArrayList<>();

                rows.add(new GenericRowAdapter.RowItem(
                        "personal",
                        R.drawable.ic_account,
                        "Personal Account",
                        "Scope all requests to personal projects & deployments",
                        currentTeamId == null ? "ACTIVE" : null,
                        null,
                        currentTeamId == null ? null : "Select",
                        null,
                        () -> selectTeam(null, null),
                        () -> selectTeam(null, null),
                        null
                ));

                if (res.getData() != null) {
                    for (VercelTeam t : res.getData()) {
                        boolean active = t.getId().equals(currentTeamId);
                        String role = t.getMembership() != null ? t.getMembership().getRole() : "MEMBER";
                        String plan = t.getBilling() != null ? t.getBilling().getPlan() : "";
                        rows.add(new GenericRowAdapter.RowItem(
                                t.getId(),
                                R.drawable.ic_team,
                                t.getName(),
                                "slug: " + t.getSlug() + (plan.isEmpty() ? "" : " · " + plan),
                                active ? "ACTIVE" : role,
                                "ID: " + t.getId(),
                                active ? null : "Switch Team",
                                null,
                                () -> selectTeam(t.getId(), t.getName()),
                                () -> selectTeam(t.getId(), t.getName()),
                                null
                        ));
                    }
                }
                adapter.submitList(rows);
            });
        });
    }

    private void selectTeam(String teamId, String teamName) {
        container.accountRepository.switchActiveTeam(teamId, teamName);
        sessionVm.refreshSession();
        showToast("Scope: " + (teamName != null ? teamName : "Personal Account"));
        nav().popBackStack();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
