package com.example.canaryrock.ui;

import android.Manifest;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.documentfile.provider.DocumentFile;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;


import com.example.canaryrock.MainActivity;
import com.example.canaryrock.R;
import com.example.canaryrock.databinding.MyDropsFragmentBinding;
import com.example.canaryrock.model.InjectedFile;
import com.example.canaryrock.repository.InjectedFileRepo;
import com.example.canaryrock.ui.adapter.InjectedFileAdapter;
import com.example.canaryrock.utils.ForegroundApp;
import com.example.canaryrock.utils.getLocation;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.File;
import java.util.List;

public class DropsFragment extends Fragment {

    private MyDropsFragmentBinding binding; // this is what matches the XML naming
    //firebase
    private FirebaseAuth auth;
    private final InjectedFileRepo repo = new InjectedFileRepo();

    //all files
    private ListenerRegistration allFilesReg;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setEnterTransition(new MaterialFadeThrough());
        setExitTransition(new MaterialFadeThrough());

        auth = FirebaseAuth.getInstance();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ){

        binding = MyDropsFragmentBinding.inflate(inflater,container,false);


        return binding.getRoot();
    }


    @RequiresApi(api = Build.VERSION_CODES.Q)
    @Override
    public void onViewCreated( //views at this point EXIST
                               @NonNull View view,
                               @Nullable Bundle savedInstanceState
    ){
        super.onViewCreated(view, savedInstanceState);


        //ALL INJECTED FILES
        //the adapter
        InjectedFileAdapter allFilesAdapter = new InjectedFileAdapter();

        //the view recycler
        RecyclerView rvLatestFiles = view.findViewById(R.id.rvAllFiles);

        //HORIZONTALLY scrollable
        rvLatestFiles.setLayoutManager(
                new GridLayoutManager(requireContext(),2)
        );
        //set the adapter
        rvLatestFiles.setAdapter(allFilesAdapter);

        //REPO get all reports interface (callback) IMPLEMENTATION -> Override both methods
        allFilesReg = repo.allFiles( new InjectedFileRepo.allFilesCallback() {
            @Override
            public void onSuccess(List<InjectedFile> files) {
                allFilesAdapter.setItems(files);
            }
            //once we got the reports list ? -> display them now in the scrollable recycle view
            //BUT cannot do it directly -> needs an ADAPTER -> give the list to the adapter

            @Override
            public void onError(Exception e) {
                Log.e("RockWatch", "latest files error", e);
            }
        });

    }


    //the dialog when tapping a rock
    public void showRockActionsDialog(InjectedFile file){
        if(file==null || !isAdded()) return;

        View content = getLayoutInflater().inflate(R.layout.dialog_picker, null);

        TextView tvTitle = content.findViewById(R.id.dialogTitle);
        TextView tvMessage = content.findViewById(R.id.dialogMessage);
        LinearLayout options = content.findViewById(R.id.dialogOptions);

        tvTitle.setText(safeText(file.getFileName()));

        String details = "Path: " + safeText(file.getFilePath())
                + "\nTemplate: " + safeText(file.getTemplateId())
                + "\nAccesses: " + file.getAccessCounter()
                + "\nMonitoring: " + (file.isMonitoringActive() ? "Active" : "Detached")
                + "\nCreated: " + (file.getCreatedAt() != null ? file.getCreatedAt().toString() : "N/A")
                + "\nLast accessed by: "+ (file.getLastAccessedBy()!=null? file.getLastAccessedBy() : "N/A")

                + "\nLast accesse location: "+ (file.getLastAccessedLocation()!=null? file.getLastAccessedLocation() : "N/A")
                ;

        tvMessage.setText(details);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(content)
                .create();

        //ACTIONS
        //1-Detach file (no longer monitored)
        Button btnDetach = new MaterialButton(
                requireContext()

        );
        btnDetach.setText("Detach");
        btnDetach.setEnabled(file.isMonitoringActive());
        btnDetach.setOnClickListener(v -> {
            detachRock(file);
            dialog.dismiss();
        });
        options.addView(btnDetach);

        //2-Delete file (BOTH locally and firestore)
        Button btnDelete = new MaterialButton(requireContext());

        btnDelete.setText("Delete");

        int deleteColor = ContextCompat.getColor(requireContext(), R.color.errorColor);
        btnDelete.setBackgroundTintList(ColorStateList.valueOf(deleteColor));
        btnDelete.setTextColor(Color.WHITE);

        btnDelete.setOnClickListener(v -> {
            deleteRock(file);
            dialog.dismiss();
        });
        options.addView(btnDelete);



        dialog.show();
    }

    private String safeText(String value) {
        return (value == null || value.trim().isEmpty()) ? "N/A" : value;
    }

    //detach + del implementations
    private void detachRock(InjectedFile file) {
        String docId = file.getId();
        if (docId == null || docId.isEmpty()) {
            showAppToast("Missing document ID");
            return;
        }

        repo.setMonitoringState(docId, false, new InjectedFileRepo.ActionCallback() {
            @Override
            public void onSuccess() {
                if (isAdded()) {
                    showAppToast("Rock detached");
                }
            }

            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    Log.e("RockWatch", "Detach failed", e);
                    showAppToast("Detach failed");
                }
            }
        });
    }

    //delete implementation
    private void deleteRock(InjectedFile file) {
        deleteLocalFile(file.getFilePath());

        String docId = file.getId();
        if (docId == null || docId.isEmpty()) {
            showAppToast("Missing document ID");
            return;
        }

        repo.deleteFile(docId, new InjectedFileRepo.ActionCallback() {
            @Override
            public void onSuccess() {
                if (isAdded()) {
                    showAppToast("Rock deleted");
                }
            }

            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    Log.e("RockWatch", "Delete failed", e);
                    showAppToast("Delete failed");
                }
            }
        });
    }

    //delete utility -> TODO move to util package
    private void deleteLocalFile(String pathOrUri) {
        if (pathOrUri == null || pathOrUri.trim().isEmpty()) return;
        try {
            Uri uri = Uri.parse(pathOrUri);
            if ("content".equalsIgnoreCase(uri.getScheme())) {
                DocumentFile docFile = DocumentFile.fromSingleUri(requireContext(), uri);
                if (docFile != null) docFile.delete();
            } else {
                File f = new File(pathOrUri);
                if (f.exists()) f.delete();
            }
        } catch (Exception e) {
            Log.e("RockWatch", "Local file delete error", e);
        }
    }

    //show toast -> also to Utils TODO
    private void showAppToast(String message) {
        if (isAdded() && getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showToast(message);
        }
    }

    @Override
    public void onDestroyView(){
        super.onDestroyView();
        binding=null;

        if (allFilesReg != null) {
            allFilesReg.remove();
            allFilesReg = null;
        }
    }

}
