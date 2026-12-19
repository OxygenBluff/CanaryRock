package com.example.canaryrock.ui.adapter;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.canaryrock.R;
import com.example.canaryrock.model.InjectedFile;
import com.example.canaryrock.ui.DropsFragment;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import lombok.NonNull;

//what's an adapter ?
//->a Recycler view => just knows how to scroll (+ recycle views)
//->this adapter CREATES (inflates) the items (injected files)
//and tells the RecyclerView how to display them
public class InjectedFileAdapter extends RecyclerView.Adapter<InjectedFileAdapter.ViewHolder> {
    //RecycleView.Adapyer = CONTRACT / template
    //must implement 3 methods : onCreateViewHolder, onBindHolder, getItemCount

    private final List<InjectedFile> items = new ArrayList<>();
    //stuff to display



    //a new list entirely
    public void setItems(List<InjectedFile> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();//must refresh !!
    }
    //ViewHolder ?
    //->findViewById = SLOW while scrolling
    //viewHolder = lightweight: holds onto the card content (text)

    //1st method -> onCreateViewHolder
    //brand new fresh cards BEFORE the recycling begins
    //parent = Recycler view ITSELF (ViewGroup)
    //viewType => when the items have DIFFERENT designs
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_latest_file, parent, false);
        return new ViewHolder(view);
    }

    //holder = a recycled OR new ViewHolder
    //position ) index of the item inside the recyclerView
    //index + content -> fills the holder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        InjectedFile file = items.get(position);

        holder.tvFileName.setText(file.getFileName());
        holder.tvFilePath.setText(file.getFilePath());
        holder.tvTemplateId.setText("Template: " + file.getTemplateId());
        holder.tvAccessCounter.setText("Accesses: " + file.getAccessCounter());

        Date createdAt = file.getCreatedAt();
        if (createdAt != null) {
            String formatted = DateFormat.getDateTimeInstance(
                    DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault()
            ).format(createdAt);
            holder.tvCreatedAt.setText(formatted);
        } else {
            holder.tvCreatedAt.setText("Pending sync...");
        }

        //CLICKABLE
        holder.itemView.setOnClickListener(v -> {

            Context context = v.getContext();

            if (context instanceof FragmentActivity) {

                FragmentManager fm = ((FragmentActivity) context).getSupportFragmentManager();
                DropsFragment dropsFragment = findDropsFragment(fm);
                if (dropsFragment != null && dropsFragment.isAdded()) {
                    dropsFragment.showRockActionsDialog(file);
                }
            }
        });


    }

    private DropsFragment findDropsFragment(FragmentManager fm) {
        for (Fragment fragment : fm.getFragments()) {
            if (fragment instanceof DropsFragment) {
                return (DropsFragment) fragment;
            }
            if (fragment != null && fragment.isAdded()) {
                DropsFragment childMatch = findDropsFragment(fragment.getChildFragmentManager());
                if (childMatch != null) {
                    return childMatch;
                }
            }
        }
        return null;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvFileName, tvFilePath, tvTemplateId, tvAccessCounter, tvCreatedAt;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            tvFilePath = itemView.findViewById(R.id.tvFilePath);
            tvTemplateId = itemView.findViewById(R.id.tvTemplateId);
            tvAccessCounter = itemView.findViewById(R.id.tvAccessCounter);
            tvCreatedAt = itemView.findViewById(R.id.tvCreatedAt);
        }
    }
}


