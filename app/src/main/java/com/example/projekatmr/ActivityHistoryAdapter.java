package com.example.projekatmr;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projekatmr.data.models.ActivityRecord;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ActivityHistoryAdapter extends RecyclerView.Adapter<ActivityHistoryAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(ActivityRecord record);
    }

    private List<ActivityRecord> records;
    private OnItemClickListener listener;

    public ActivityHistoryAdapter(List<ActivityRecord> records, OnItemClickListener listener) {
        this.records = records;
        this.listener = listener;
    }

    public void updateData(List<ActivityRecord> newRecords) {
        this.records = newRecords;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_activity_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ActivityRecord record = records.get(position);

        holder.activityType.setText(record.getActivityType());

        long millis = record.getDurationMillis();
        int hours = (int) (millis / 3600000);
        int minutes = (int) ((millis % 3600000) / 60000);
        int seconds = (int) ((millis % 60000) / 1000);
        holder.duration.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds));

        String name = record.getName();
        if (name != null && !name.isEmpty()) {
            holder.name.setText(name);
            holder.name.setVisibility(View.VISIBLE);
        } else {
            holder.name.setVisibility(View.GONE);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("d.M.yyyy. HH:mm", Locale.getDefault());
        holder.date.setText(sdf.format(new Date(record.getEndTime())));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(record);
            }
        });
    }

    @Override
    public int getItemCount() {
        return records != null ? records.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView activityType, duration, name, date;

        ViewHolder(View itemView) {
            super(itemView);
            activityType = itemView.findViewById(R.id.history_activity_type);
            duration = itemView.findViewById(R.id.history_duration);
            name = itemView.findViewById(R.id.history_name);
            date = itemView.findViewById(R.id.history_date);
        }
    }
}
