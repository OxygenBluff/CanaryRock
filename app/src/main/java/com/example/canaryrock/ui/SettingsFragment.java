package com.example.canaryrock.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.canaryrock.R;
import com.example.canaryrock.databinding.HomeFragmentBinding;
import com.example.canaryrock.databinding.SettingsFragmentBinding;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.FirebaseUserMetadata;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SettingsFragment extends Fragment {

    private SettingsFragmentBinding binding;
    //firebase
    private FirebaseAuth auth;

    //NOTIFICATIONS
    private static final String PREFS_NAME = "rockwatch_prefs";
    private static final String KEY_PUSH_ENABLED = "push_notifications_enabled";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setEnterTransition(new MaterialFadeThrough());
        setExitTransition(new MaterialFadeThrough());

        auth = FirebaseAuth.getInstance();
    }

    @Nullable
    @Override
    public View onCreateView(//Inflating
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ){

        binding = SettingsFragmentBinding.inflate(inflater,container,false);

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(//the one
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ){
        super.onViewCreated(view, savedInstanceState);
        setProfileData();

        //logout listner
        view.findViewById(R.id.settings_logout).setOnClickListener(v->{
            showLogoutDialog();
        });

        //notifications listener
        View pushCard = view.findViewById(R.id.settings_push_notifications);
        setupPushNotificationsToggle(pushCard);


    }

    @Override
    public void onDestroyView(){
        super.onDestroyView();
        binding=null;
    }

    //Username initials + account data
    private void setProfileData(){
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if(user==null){
            return;
            //NA ?
        }

        String username = user.getDisplayName();
        String displayedName = (username!=null && !username.trim().isEmpty())
                ? username.trim() : "User";

        String email = user.getEmail() !=null ? user.getEmail() :"(couldn't find user email)";

        String initials = extractInitials(username);

        //UI
        binding.settingsInitials.setText(getString(R.string.Initials,initials));
        binding.settingsUsername.setText(getString(R.string.settings_username,displayedName));
        binding.settingsEmail.setText(getString(R.string.settings_email,email));

        //Account created ? -> Metadata...
        FirebaseUserMetadata metadata = user.getMetadata();

        if (metadata != null && metadata.getCreationTimestamp() > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            String formattedDate = sdf.format(new Date(metadata.getCreationTimestamp()));
            binding.settingsAccountCreation.setText(getString(R.string.settings_account_creation,formattedDate));
        }



    }

    private String extractInitials(String name){
        if (name == null || name.trim().isEmpty()) {
            return "N/A";
        }
        String[] parts = name.trim().split("\\s+"); //split on WHITE SPACES !!
        // \\s+ = one or more whitspace wharacters -> gives back an ARRAY [ , ]
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase(Locale.ROOT);
            //force them into STRINGS not some weird ASCII addition
        }
        return String.valueOf(parts[0].charAt(0)).toUpperCase(Locale.ROOT);
    }

    // NOTIFCATIONS TOGGLER
    private void setupPushNotificationsToggle(View pushTarget) {
        if (pushTarget == null || !isAdded()) return;
        //!isAdded = view not added to the FRAGMENT MANAGER

        TextView tvPush = (pushTarget instanceof TextView)
                ? (TextView) pushTarget
                : pushTarget.findViewById(R.id.settings_push_notifications);

        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean enabled = prefs.getBoolean(KEY_PUSH_ENABLED, true);
        if (tvPush != null) {
            updatePushText(tvPush, enabled);
        }

        pushTarget.setOnClickListener(v -> {
            boolean nextState = !prefs.getBoolean(KEY_PUSH_ENABLED, true);
            prefs.edit().putBoolean(KEY_PUSH_ENABLED, nextState).apply();
            if (tvPush != null) {
                updatePushText(tvPush, nextState);
            }
        });
    }

    private void updatePushText(TextView tvPush, boolean enabled) {
        tvPush.setText("Push notifications: " + (enabled ? "ON" : "OFF"));
    }


    //LOG OUT dialog: same pattern
    //firebase . signout
    private void showLogoutDialog() {
        if (!isAdded()) return;

        View content = getLayoutInflater().inflate(R.layout.dialog_picker, null);

        TextView tvTitle = content.findViewById(R.id.dialogTitle);
        TextView tvMessage = content.findViewById(R.id.dialogMessage);
        LinearLayout options = content.findViewById(R.id.dialogOptions);

        tvTitle.setText("Log out");
        tvMessage.setText("Are you sure you want to log out?");

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(content)
                .create();

        MaterialButton btnLogout = new MaterialButton(requireContext());
        btnLogout.setText("Log out");

        int redColor = ContextCompat.getColor(requireContext(), R.color.errorColor);
        btnLogout.setBackgroundTintList(ColorStateList.valueOf(redColor));
        btnLogout.setTextColor(Color.WHITE);

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            dialog.dismiss();
            //TO SIGN UP SCREEN
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_settings_to_signUp);
        });

        options.addView(btnLogout);
        dialog.show();
    }

}
