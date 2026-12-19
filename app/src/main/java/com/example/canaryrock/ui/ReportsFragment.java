package com.example.canaryrock.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.canaryrock.R;
import com.example.canaryrock.databinding.HomeFragmentBinding;
import com.example.canaryrock.databinding.ReportsFragmentBinding;
import com.example.canaryrock.model.Report;
import com.example.canaryrock.repository.InjectedFileRepo;
import com.example.canaryrock.repository.ReportRepo;
import com.example.canaryrock.ui.adapter.ReportAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;
import java.util.Locale;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

public class ReportsFragment extends Fragment {

    private ReportsFragmentBinding binding;
    //firebase
    private FirebaseAuth auth;

    //all reports
    private ListenerRegistration reportsReg;

    private final ReportRepo repo = new ReportRepo();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setEnterTransition(new MaterialFadeThrough());
        setExitTransition(new MaterialFadeThrough());

        auth = FirebaseAuth.getInstance();
    }

    //ALL REPORTS
    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        // ALL REPORTS (vertically scrollable, 1 column)
        ReportAdapter reportAdapter = new ReportAdapter(report -> showReportDialog(report));
        RecyclerView rvReports = view.findViewById(R.id.rvAllReports);

        rvReports.setLayoutManager(
                new LinearLayoutManager(requireContext(), RecyclerView.VERTICAL, false)
        );
        rvReports.setAdapter(reportAdapter);

        reportsReg = repo.allReports(new ReportRepo.AllReportsCallback() {
            @Override
            public void onSuccess(List<Report> reports) {
                reportAdapter.setItems(reports);
            }

            @Override
            public void onError(Exception e) {
                Log.e("RockWatch", "reports error", e);
            }
        });
    }

    @Nullable
    @Override
    public View onCreateView( // for FRAGMENTS
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ){

        binding = ReportsFragmentBinding.inflate(inflater,container,false);



        return binding.getRoot();
    }

    //REPORT DIALOG
    private void showReportDialog(Report report) {
        if (report == null || !isAdded()) return;

        ViewGroup parent = (ViewGroup) requireView();
        View content = getLayoutInflater().inflate(R.layout.dialog_report_details, parent, false);

        TextView tvSubtitle = content.findViewById(R.id.tvDialogReportSubtitle);
        TextView tvFileName = content.findViewById(R.id.tvDetailFileName);
        TextView tvLocation = content.findViewById(R.id.tvDetailLocation);
        TextView tvAccessedBy = content.findViewById(R.id.tvDetailAccessedBy);
        TextView tvSummary = content.findViewById(R.id.tvDetailSummary);
        TextView tvAccessCount = content.findViewById(R.id.tvDetailAccessCount);
        TextView tvReportId = content.findViewById(R.id.tvDetailReportId);
        MaterialButton btnClose = content.findViewById(R.id.btnCloseReportDialog);

        //Medium timeDate -| Dec dd,yyyy only
        //ti;e style short -> date format . short -> no seconds
        String formattedDate = report.getCreatedAt() != null
                ? DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()
        ).format(report.getCreatedAt())
                : "Pending sync...";

        tvSubtitle.setText(formattedDate);
        tvFileName.setText(nonEmptyOrFallback(report.getFileName(), "Unknown file"));
        tvLocation.setText(nonEmptyOrFallback(report.getLocation(), "Unknown path"));
        tvAccessedBy.setText(nonEmptyOrFallback(report.getAccessedBy(), "Unknown process"));
        tvSummary.setText(nonEmptyOrFallback(report.getChangeSummary(), "No summary recorded"));
        tvAccessCount.setText("#" + report.getAccessCountAfter());
        tvReportId.setText(nonEmptyOrFallback(report.getId(), "—"));

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(content)
                .create();

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private String nonEmptyOrFallback(String value, String fallback) {
        return (value != null && !value.trim().isEmpty()) ? value : fallback;
    }

    @Override
    public void onDestroyView(){
        super.onDestroyView();
        binding=null;

        if (reportsReg != null) {
            reportsReg.remove();
            reportsReg = null;
        }
    }

}
