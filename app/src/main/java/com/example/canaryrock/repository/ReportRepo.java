package com.example.canaryrock.repository;

import com.example.canaryrock.model.Report;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class ReportRepo {

    public interface AllReportsCallback {
        void onSuccess(List<Report> reports);
        void onError(Exception e);
    }

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    public ReportRepo() {
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
    }

    public ListenerRegistration allReports(AllReportsCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            if (callback != null) {
                callback.onError(new IllegalStateException("No authenticated user"));
            }
            return null;
        }

        return db.collection("users")
                .document(user.getUid())
                .collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        if (callback != null) {
                            callback.onError(error);
                        }
                        return;
                    }

                    List<Report> list = new ArrayList<>();
                    if (snapshots != null) {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            Report report = doc.toObject(Report.class);
                            if (report != null) {
                                if (report.getId() == null || report.getId().isEmpty()) {
                                    report.setId(doc.getId());
                                }
                                list.add(report);
                            }
                        }
                    }

                    if (callback != null) {
                        callback.onSuccess(list);
                    }
                });
    }
}
