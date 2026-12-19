package com.example.canaryrock.ui;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.canaryrock.MainActivity;
import com.example.canaryrock.R;
import com.example.canaryrock.databinding.HomeFragmentBinding;
import com.example.canaryrock.databinding.LogInFragmentBinding;
import com.example.canaryrock.model.InjectedFile;
import com.example.canaryrock.model.Template;
import com.example.canaryrock.repository.InjectedFileRepo;
import com.example.canaryrock.ui.adapter.InjectedFileAdapter;
import com.example.canaryrock.utils.FileInjector;
import com.example.canaryrock.utils.FileWatcher;
import com.example.canaryrock.utils.ForegroundApp;
import com.example.canaryrock.utils.TemplateUtil;
import com.example.canaryrock.utils.getLocation;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.firebase.Firebase;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import org.w3c.dom.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class HomeFragment extends Fragment {

    private HomeFragmentBinding binding;
    //firebase
    private FirebaseAuth auth;

    //repo
    private final InjectedFileRepo repo = new InjectedFileRepo();


    private String selectedFileType=null;
    private Uri selectedFolderUri; //location

    private List<Template> templates;
    private Template selectedTemplate;

    //watcher uril
    private FileWatcher watcher;

    //foreground app
    private static boolean askedForUsageAccess = false;
    //location
    private static boolean askedForLocationPermission = false;

    //latest files
    private ListenerRegistration latestFilesReg;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarse = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                Log.d("RockWatch", "Location permission result: fine=" + fine + ", coarse=" + coarse);
            });



    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setEnterTransition(new MaterialFadeThrough());
        setExitTransition(new MaterialFadeThrough());

        auth = FirebaseAuth.getInstance();

        watcher = new FileWatcher(requireContext().getApplicationContext(), (fileId, app,location) -> {
            repo.recordAccess(fileId, app,location);
        });
    }

    //onCreate = runs BEFORE the view is even created ONCE !!
    //onCreateView -> would be re created every time view is rebuilt..

    @Nullable
    @Override
    public View onCreateView( //JUST creates the layout, inflates
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ){

        binding = HomeFragmentBinding.inflate(inflater,container,false);


        //the temmplate list building
        templates= TemplateUtil.allTemplates(requireContext());


        //type trigger
        binding.homeFiletypeInputTrigger.setOnClickListener(v-> showFileTypeDialog());

        //content trigger

        binding.homeFileTemplateTrigger.setOnClickListener(v->{
            if(selectedFileType!=null){
                showFileTemplateDialog(selectedFileType);
            }else{
                if(getActivity() instanceof MainActivity){
                    ((MainActivity) getActivity())
                            .showToast("Pick a file type first");
                    //showToast method -> in MainActivity
                    //must REFERENCE it to the main activity that HOSTS that fragment !!

                    //getAcitivty() -> returns that host as a GENERIC activity
                    //not exactly MainActivity

                    //instnaceof ->a class or subclass
                    //the fragment must be ATTACHED to main activity
                }

            }

            });


        //welcome + username ?
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        //OPEN file tree !!!
        binding.homeFileLocation.setOnClickListener(v->
                folderPicker.launch(null)
                );

        if(user!=null){
            String username = user.getDisplayName();
            if(username!=null){
                binding.welcomeHeader.setText(getString(R.string.welcoome_header,username));
                //wow so getString adds the parameter...
            }
        }

        //CREATING THE ROCK FILE
        binding.createRockButton.setOnClickListener(v->{
            try {
                String fileName = binding.homeFilenameInput.getText().toString().trim();

                //no filetype or template -> error in toast
                if (selectedFolderUri == null || fileName.isEmpty()
                        || selectedFileType == null || selectedTemplate == null) {
                    ((MainActivity) requireActivity()).showToast("Fill in every field first");
                    return;
                }

                Uri fileUri = FileInjector.inject(
                        requireContext(),
                        selectedFolderUri,
                        fileName,
                        selectedFileType,
                        selectedTemplate.getContent()
                );
                //-> object -> to firebase

                //watcher needs a plain filesystem path not the content:// URI

                String folderSegment = DocumentsContract.getTreeDocumentId(selectedFolderUri);   // "primary:Documents"
                String filePath = folderSegment.replace("primary:", "/storage/emulated/0/")
                        + "/" + fileName + selectedFileType;

                InjectedFile injectedFile = InjectedFile.builder()
                        .fileUri(fileUri.toString())
                        .folderUri(selectedFolderUri.toString())
                        .fileName(fileName)
                        .filePath(filePath)
                        .templateId(selectedTemplate !=null ? selectedTemplate.getLabel(): null)
                        .extension(selectedFileType)
                        .build();

                //SAVE IT
                //callback -> auto adds Override methods.. Whoa
                repo.save(injectedFile, new InjectedFileRepo.Save() {
                    @Override
                    public void onSuccess() {
                        //UI
                        binding.homeFilenameInput.setText("");
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).showToast("Rock created Successfully!");
                        }
                        //WATCH THE FILE
                        watcher.watch(injectedFile.getId(),injectedFile.getFilePath());
                    }
                    @Override
                    public void onError(@NonNull Exception e) {
                        String msg = e.getMessage() != null ? e.getMessage() : "Firestore error";
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).showToast("Couldn't save the created Rock. " + msg);
                        }
                    }
                });



            }catch (Exception e){
                if(getActivity() instanceof MainActivity) {
                    String exceptionMsg= e.getMessage() !=null ? e.getMessage() : "An unexpected error has occurred";
                    ((MainActivity) getActivity())
                            .showToast(exceptionMsg);
                }

            }
        });



        return binding.getRoot();
    }

    //DIALOG
    private void showFileTypeDialog(){
        //SO THE BASE = the built in google (bad) dialog
        //BUT inflate the SPECIFIC CONTENT just in time here

        View content = getLayoutInflater().inflate(R.layout.dialog_picker,null);
        ((TextView) content.findViewById(R.id.dialogTitle)).setText("File type");
        ((TextView) content.findViewById(R.id.dialogMessage)).setText("Pick what the rock should look like.");
        LinearLayout options = content.findViewById(R.id.dialogOptions);

        //  WHY THE CASTING ?
        //TODO
        //-> inflate and findViewById return a GENERIC VIEW = parent type of EVERYTHING
        //but has not setText. -> cast it to whatever needed



        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(content) //!!
                .create();

        //types must be UNIQUE in the dialog -> distinct !!
        List<String> types= templates.stream()
                .map(Template::getType)
                .distinct()
                .collect(Collectors.toList());

        for (String type: types){
            TextView option = (TextView) getLayoutInflater()
                    .inflate(R.layout.dialog_option,options,false);

            option.setText(type);

            option.setOnClickListener(v->{
                if(!type.equals(selectedFileType)){
                    //SELECTED ONE
                    selectedFileType=type;
                    //RESET the template ?
                    selectedTemplate=null;
                    binding.homeFileTemplateInput.setText("");
                }
                //UI
                binding.homeFiletypeInput.setText(type);
                dialog.dismiss();

            });
            options.addView(option); //ADD VIEW whoa
        }

        dialog.show();

        //which = the INDEX of the row, so fileTypes[which] = the chosen item

    }

    //selected a file type ?  -> filter + show available templates by also their type
    private void showFileTemplateDialog(String selectedType){
        if(selectedType==null || selectedType.isEmpty()){
            return; //TODO EMPTY TOAST ?
        }
       List<Template> availableTemplates = templates.stream()
               .filter(type->type.getType().equalsIgnoreCase(selectedType))
               .collect(Collectors.toList());
       //WHY DOES toList require ANDROID 14 ?? nope

        View content = getLayoutInflater().inflate(R.layout.dialog_picker,null);
        ((TextView) content.findViewById(R.id.dialogTitle)).setText("Pick a template");
        ((TextView) content.findViewById(R.id.dialogMessage)).setText("Starter file content templates to get your rock working fast");
        LinearLayout options = content.findViewById(R.id.dialogOptions);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(content)
                .create();

        for (Template t: availableTemplates){
            TextView option = (TextView) getLayoutInflater()
                    .inflate(R.layout.dialog_option,options,false);

            option.setText(t.getLabel());

            option.setOnClickListener(v->{
                //SELECTED ONE
                selectedTemplate=t;
                //UI
                binding.homeFiletypeInput.setText(t.getType());
                binding.homeFileTemplateInput.setText(t.getLabel());

                dialog.dismiss();
            });
            options.addView(option);
        }

        dialog.show();

    }

    //LOCATION SELECTION !
    private final ActivityResultLauncher<Uri> folderPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocumentTree(),uri->{
                if(uri==null ||binding==null) return;
                requireContext().getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                selectedFolderUri=uri;
                String path = uri.getLastPathSegment();
                if(path!=null) path = path.replace("primary","Internal storage/");
                binding.homePathInput.setText(path);//full string is MASSIVE
            });

    @RequiresApi(api = Build.VERSION_CODES.Q)
    @Override
    public void onViewCreated( //views at this point EXIST
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ){
        super.onViewCreated(view, savedInstanceState);

        //PERMISSIONS TO GET THE FOREGORUND APP
        if (!ForegroundApp.hasAccess(requireContext()) && !askedForUsageAccess) {
            askedForUsageAccess = true;   // otherwise on every visit..
            ForegroundApp.openSettings(requireContext());
        }

        //PERMISSIONS TO GET DEVICE LOCATION
        if (!getLocation.hasPermission(requireContext()) && !askedForLocationPermission) {
            askedForLocationPermission = true;
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }

        //LATEST 5 INJECTED FILES
        //the adapter
        InjectedFileAdapter latestAdapter = new InjectedFileAdapter();
        //the view recycler
        RecyclerView rvLatestFiles = view.findViewById(R.id.rvLatestFiles);

        //HORIZONTALLY scrollable
        rvLatestFiles.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        //set the adapter
        rvLatestFiles.setAdapter(latestAdapter);

        latestFilesReg = repo.lastestFiles(5, new InjectedFileRepo.LatestFilesCallback() {
            @Override
            public void onChanged(List<InjectedFile> files) {
                latestAdapter.setItems(files);
            }

            @Override
            public void onError(Exception e) {
                Log.e("RockWatch", "latest files error", e);
            }
        });


    }

    //TODO, remove the watcher stop part
    @Override
    public void onDestroyView(){
        super.onDestroyView();
        binding=null;

        watcher.stopAll();
    }

}
