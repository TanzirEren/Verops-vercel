package com.verops.jxs.adapter;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.verops.jxs.databinding.ItemEnvVarBinding;
import com.verops.jxs.model.EnvVariable;
import java.util.ArrayList;
import java.util.List;

public class EnvVarAdapter extends RecyclerView.Adapter<EnvVarAdapter.Holder> {
    public interface Listener {
        void onEdit(EnvVariable env);
        void onDelete(EnvVariable env);
    }

    private final List<EnvVariable> items = new ArrayList<>();
    private final Listener listener;

    public EnvVarAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<EnvVariable> envs) {
        items.clear();
        if (envs != null) items.addAll(envs);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemEnvVarBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        EnvVariable env = items.get(position);
        h.b.tvEnvKey.setText(env.getKey());
        h.b.tvEnvValue.setText(env.getDisplayValue());
        h.b.tvEnvType.setText(env.getType().toUpperCase());
        String targets = env.getTarget() != null ? TextUtils.join(", ", env.getTarget()) : "all";
        if (env.getGitBranch() != null && !env.getGitBranch().isEmpty()) {
            targets += " · branch:" + env.getGitBranch();
        }
        h.b.tvEnvTargets.setText(targets);
        h.b.btnEnvEdit.setOnClickListener(v -> listener.onEdit(env));
        h.b.btnEnvDelete.setOnClickListener(v -> listener.onDelete(env));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemEnvVarBinding b;
        Holder(ItemEnvVarBinding b) { super(b.getRoot()); this.b = b; }
    }
}
