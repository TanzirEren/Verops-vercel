package com.verops.jxs.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.verops.jxs.databinding.ItemDeploymentBinding;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.GlassStyleHelper;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DeploymentAdapter extends RecyclerView.Adapter<DeploymentAdapter.Holder> {
    public interface Listener {
        void onDeploymentClick(VercelDeployment deployment);
    }

    private final List<VercelDeployment> items = new ArrayList<>();
    private final Listener listener;

    public DeploymentAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<VercelDeployment> deployments) {
        items.clear();
        if (deployments != null) items.addAll(deployments);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemDeploymentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        VercelDeployment d = items.get(position);
        h.b.tvDeployName.setText(d.getName() != null ? d.getName() : d.getUid());
        h.b.tvDeployTarget.setText("production".equalsIgnoreCase(d.getTarget()) ? "PROD" : "PREVIEW");
        GlassStyleHelper.styleDeploymentStateBadge(h.b.tvDeployState, d.getReadyState());
        h.b.tvDeployUrl.setText(d.getHttpsUrl());

        String commitMsg = d.getCommitMessage();
        h.b.tvDeployCommit.setText(commitMsg != null && !commitMsg.isEmpty() ? commitMsg : "Direct mobile/API deployment");

        String branch = d.getGitBranch();
        String creator = d.getCreator() != null && d.getCreator().getUsername() != null ? d.getCreator().getUsername() : "cli";
        h.b.tvDeployBranch.setText((branch != null ? branch : "manual") + " · " + creator);
        h.b.tvDeployTime.setText(TimeFormatter.relativeTime(d.getCreatedAt()));

        h.b.getRoot().setOnClickListener(v -> listener.onDeploymentClick(d));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemDeploymentBinding b;
        Holder(ItemDeploymentBinding b) { super(b.getRoot()); this.b = b; }
    }
}
