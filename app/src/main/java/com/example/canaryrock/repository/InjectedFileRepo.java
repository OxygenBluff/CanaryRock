package com.example.canaryrock.repository;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.canaryrock.R;
import com.example.canaryrock.model.InjectedFile;
import com.example.canaryrock.model.Report;
import com.google.firebase.Firebase;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class InjectedFileRepo {
    //hmm each callback -> onSuccess and on error unified
    public interface Save{
        void onSuccess();
        void onError(@NonNull Exception e);
    }

    //firestore DB -> Collections
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private static final String CHANNEL_ID = "rockwatch_reports";

    //latestFiles callback -> same pattern onError + this time onChanged (the files)
    public interface LatestFilesCallback {
        void onChanged(List<InjectedFile> files);
        void onError(Exception e);
    }
    //all of them
    public interface allFilesCallback{
        void onSuccess(List<InjectedFile> files);
        void onError(Exception e);
    }

    //ACTIONS: Detach and Delete
    public interface ActionCallback {
        void onSuccess();
        void onError(Exception e);
    }


    //1-Fonction SAVE injceted file object (custom) to Firestore
    public void save(@NonNull InjectedFile file, @NonNull Save save) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            save.onError(new IllegalStateException("authentication is required for this feature"));
            return;
        }

        //Firestore DB structure: users/{uid}/injectedFiles/{fileId}

        db.collection("users")
                .document(user.getUid())//Unique user by Uid -> document
                .collection("injcetedFiles") // sub collcetion
                .document(file.getId())// doc
                .set(file) // creation = ACTION
                .addOnSuccessListener(unused -> {
                    save.onSuccess();
                })
                .addOnFailureListener(save::onError);



    }

    //access -> record it
    //+ TODO PUSH REPORT
    public void recordAccess(String fileId, String app, String lastlocation) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        DocumentReference fileRef = db.collection("users")
                .document(user.getUid())
                .collection("injcetedFiles")
                .document(fileId);

        // Holder -> the lambda can pass both nextCount and resolvedFileName out
        //TODO investigate how this works ???
        final String[] resolvedFileName = { fileId };

        //Transaction -> Read THEN write in the same function
        //read the document: transaction.get(fileRef)

        //TODO java lambdas -> need local variables that are FINAL !!
        // array reference NEVER changes ! -> it works !

        db.runTransaction(transaction -> {
            DocumentSnapshot snap = transaction.get(fileRef);
            String nameFromDoc = snap.getString("fileName");

            if (nameFromDoc != null && !nameFromDoc.isEmpty()) {
                resolvedFileName[0] = nameFromDoc;
            }

            //on access -> Increment counter
            Long currentCount = snap.getLong("accessCounter");
            int nextCount = (currentCount != null ? currentCount.intValue() : 0) + 1;

            transaction.update(fileRef,
                    "accessCounter", FieldValue.increment(1),
                    "lastAccessedAt", FieldValue.serverTimestamp(),
                    "lastAccessedBy", app,
                    "lastAccessedLocation", lastlocation);

            return nextCount;
        }).addOnSuccessListener(nextCount -> {
            Log.d("RockWatch", "firestore updated");
            pushReport(fileId, resolvedFileName[0], app, lastlocation, nextCount);
        }).addOnFailureListener(e ->
                Log.e("RockWatch", "firestore FAILED: " + e.getMessage()));
    }

    //for home fragment -> latest 5 rocks:
    //snapshot listener = Listener Registration = because firestore = ASYNCHRONE !!
    //returns a ListenerRegistrartion immediately -> delivers the files later VIA THE CALLBACK !!
    public ListenerRegistration lastestFiles (int limit, LatestFilesCallback callback ) {
        //who ?
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onError(
                    new IllegalArgumentException("Couldn't find user profile")
            );
            return null;
        }

        //all -> orderBy date desc ->limit
        //snapshot => opens a LIVE STREAM to the query!!
        //REAL TIME UPDATES !! it's what allows those
        return db.collection("users")
                .document(user.getUid())
                .collection("injcetedFiles")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)

                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        callback.onError(e);
                        return;
                    }
                    if (snapshots == null) return;

                    List<InjectedFile> files = new ArrayList<>();

                    for (DocumentSnapshot document : snapshots.getDocuments()) {
                        InjectedFile item = document.toObject(InjectedFile.class);
                        if (item != null) {
                            if (item.getId() == null) {
                                item.setId(document.getId());
                            }
                            files.add(item);
                        }
                    }
                    callback.onChanged(files);
                    //so the interface gets it ?
                    //-> the IMPLEMENTATION of that method receives the files !!
                    //to the adpter now (setItems)
                });
    }

    //get all injected files
    public ListenerRegistration allFiles ( allFilesCallback callback ) {
        //who ?
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onError(
                    new IllegalArgumentException("Couldn't find user profile")
            );
            return null;
        }

        //all -> orderBy date desc ->limit
        return db.collection("users")
                .document(user.getUid())
                .collection("injcetedFiles")
                .orderBy("createdAt", Query.Direction.DESCENDING)

                .addSnapshotListener((snapshots, e) -> {
                    //opens a firestore stream!
                    //how to close it ? -> .remove() in onDestroyView() !
                    if (e != null) {
                        callback.onError(e);
                        return;
                    }
                    if (snapshots == null) return;

                    List<InjectedFile> files = new ArrayList<>();
                    for (DocumentSnapshot document : snapshots.getDocuments()) {
                        InjectedFile item = document.toObject(InjectedFile.class);
                        if (item != null) {
                            if (item.getId() == null) {
                                item.setId(document.getId());
                            }
                            files.add(item);
                        }
                    }
                    callback.onSuccess(files);
                });
    }

    //Detach, or attach State
    public void setMonitoringState(String docId, boolean active, ActionCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onError(new IllegalStateException("No signed-in user"));
            return;
        }

        db.collection("users")
                .document(user.getUid())
                .collection("injcetedFiles")
                .document(docId)
                .update("monitoringActive", active)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    //delete -> locally + firestore
    public void deleteFile(String docId, ActionCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onError(new IllegalStateException("No signed-in user"));
            return;
        }

        db.collection("users")
                .document(user.getUid())
                .collection("injcetedFiles")
                .document(docId)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    //REPORT -> inside record access same thing
    private void pushReport(String fileId, String fileName, String app, String lastLocation, int accessCountAfter) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;


        CollectionReference reportsRef = db.collection("users")
                .document(user.getUid())
                .collection("reports");

        DocumentReference newReportRef = reportsRef.document();
        String summary = "Accessed by " + app + " • count: " + accessCountAfter;

        Report report = new Report(
                newReportRef.getId(),
                fileId,
                fileName,
                summary,
                app,
                lastLocation,
                accessCountAfter,
                null // -> serverTimestamp fills it
        );

        newReportRef.set(report)
                .addOnSuccessListener(v -> {
                    Log.d("RockWatch", "report pushed: " + newReportRef.getId());
                    showReportNotificationIfEnabled(report);
                })
                .addOnFailureListener(e ->
                        Log.e("RockWatch", "report push FAILED: " + e.getMessage()));
    }

    //ANDROID PUSH NOTIFICATIONS
    //checks shared prefs (key, value internal storage) for the notifcation boolean
    private void showReportNotificationIfEnabled(Report report) {
        if (report == null) return;

        Context context = FirebaseApp.getInstance().getApplicationContext();

        SharedPreferences prefs = context.getSharedPreferences("rockwatch_prefs", Context.MODE_PRIVATE);

        if (!prefs.getBoolean("push_notifications_enabled", true)) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "File Reports",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            manager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.splash_rock)
                .setContentTitle(report.getFileName() != null ? report.getFileName() : "Canary File Alert")
                .setContentText(report.getChangeSummary() != null ? report.getChangeSummary() : "File activity recorded")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        manager.notify(report.getId() != null ? report.getId().hashCode() : (int) System.currentTimeMillis(), builder.build());
    }



}
