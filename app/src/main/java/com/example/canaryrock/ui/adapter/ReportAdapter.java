package com.example.canaryrock.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.canaryrock.R;
import com.example.canaryrock.model.Report;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import lombok.NonNull;

public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.ViewHolder> {

    public interface OnReportClickListener {
        void onReportClick(Report report);
    }

    private final List<Report> items = new ArrayList<>();
    private final OnReportClickListener clickListener;

    public ReportAdapter(OnReportClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void setItems(List<Report> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.report_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Report report = items.get(position);

        holder.tvReportFileName.setText(report.getFileName());
        holder.tvReportSummary.setText(report.getChangeSummary());
        holder.tvReportAccessedBy.setText("Accessed by: " + report.getAccessedBy());
        holder.tvReportAccessCount.setText("Accesses: " + report.getAccessCountAfter());

        Date createdAt = report.getCreatedAt();
        if (createdAt != null) {
            String formatted = DateFormat.getDateTimeInstance(
                    DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault()
            ).format(createdAt);
            holder.tvReportCreatedAt.setText(formatted);
        } else {
            holder.tvReportCreatedAt.setText("Pending sync...");
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onReportClick(report);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvReportFileName, tvReportSummary, tvReportAccessedBy,
                tvReportAccessCount, tvReportCreatedAt;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvReportFileName = itemView.findViewById(R.id.tvReportFileName);
            tvReportSummary = itemView.findViewById(R.id.tvReportSummary);
            tvReportAccessedBy = itemView.findViewById(R.id.tvReportAccessedBy);
            tvReportAccessCount = itemView.findViewById(R.id.tvReportAccessCount);
            tvReportCreatedAt = itemView.findViewById(R.id.tvReportCreatedAt);
        }
    }
}