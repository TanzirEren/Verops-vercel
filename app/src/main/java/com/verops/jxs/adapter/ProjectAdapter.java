package com.verops.jxs.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.verops.jxs.databinding.ItemProjectBinding;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.utility.GlassStyleHelper;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ProjectAdapter extends RecyclerView.Adapter<ProjectAdapter.Holder> {
    public interface Listener {
        void onProjectClick(VercelProject project);
        void onProjectMenuClick(VercelProject project, android.view.View anchor);
    }

    private final List<VercelProject> items = new ArrayList<>();
    private final Listener listener;

    public ProjectAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<VercelProject> projects) {
        items.clear();
        if (projects != null) items.addAll(projects);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemProjectBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        VercelProject p = items.get(position);
        h.b.tvProjectName.setText(p.getName());
        h.b.tvProjectUrl.setText(p.getProductionUrl());
        h.b.tvProjectFramework.setText(p.getFramework() != null && !p.getFramework().isEmpty() ? p.getFramework() : "other");
        h.b.tvProjectRepo.setText(p.getLink() != null ? p.getLink().getDisplayRepo() : "Direct Upload");

        VercelDeployment latest = p.getPrimaryDeployment();
        String state = latest != null ? latest.getReadyState() : "IDLE";
        long ts = latest != null && latest.getCreatedAt() > 0 ? latest.getCreatedAt() : p.getUpdatedAt();
        GlassStyleHelper.styleDeploymentStateBadge(h.b.tvProjectStatus, state);
        h.b.tvProjectTime.setText(TimeFormatter.relativeTime(ts));

        h.b.getRoot().setOnClickListener(v -> listener.onProjectClick(p));
        h.b.btnProjectMore.setOnClickListener(v -> listener.onProjectMenuClick(p, v));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemProjectBinding b;
        Holder(ItemProjectBinding b) { super(b.getRoot()); this.b = b; }
    }
}
