package com.verops.jxs.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.verops.jxs.R;
import com.verops.jxs.databinding.ItemLogLineBinding;
import com.verops.jxs.utility.TimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class LogLineAdapter extends RecyclerView.Adapter<LogLineAdapter.Holder> {
    public static class LogLine {
        public final long timestamp;
        public final String text;
        public final boolean isError;

        public LogLine(long timestamp, String text, boolean isError) {
            this.timestamp = timestamp;
            this.text = text;
            this.isError = isError;
        }
    }

    private final List<LogLine> items = new ArrayList<>();

    public void submitList(List<LogLine> lines) {
        items.clear();
        if (lines != null) items.addAll(lines);
        notifyDataSetChanged();
    }

    public String dumpAllText() {
        StringBuilder sb = new StringBuilder();
        for (LogLine l : items) {
            sb.append("[").append(TimeFormatter.formatDateTime(l.timestamp)).append("] ")
                    .append(l.text).append("\n");
        }
        return sb.toString();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemLogLineBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        LogLine line = items.get(position);
        h.b.tvLogTime.setText(TimeFormatter.formatDateTime(line.timestamp));
        h.b.tvLogText.setText(line.text);
        int color = line.isError
                ? ContextCompat.getColor(h.itemView.getContext(), R.color.status_error_bg)
                : ContextCompat.getColor(h.itemView.getContext(), R.color.verops_terminal_fg);
        h.b.tvLogText.setTextColor(color);
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemLogLineBinding b;
        Holder(ItemLogLineBinding b) { super(b.getRoot()); this.b = b; }
    }
}
