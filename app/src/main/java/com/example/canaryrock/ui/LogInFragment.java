package com.example.canaryrock.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.canaryrock.R;
import com.example.canaryrock.databinding.LogInFragmentBinding;
import com.example.canaryrock.utils.AuthErrors;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.UserProfileChangeRequest;

public class LogInFragment extends Fragment {

    private LogInFragmentBinding binding;
    //firebase
    private FirebaseAuth auth;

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

        binding = LogInFragmentBinding.inflate(inflater,container,false);

        binding.loginButton.setOnClickListener(v->
                login()
                );

        binding.SignupLink.setOnClickListener(v->
                        NavHostFragment.findNavController(this)
                                .navigate(R.id.action_login_to_signUp));
        //.navigate takes the ACTION ID from nav_graph.xml omg..

        return binding.getRoot();
    }

    @Override
    public void onDestroyView(){
        super.onDestroyView();
        binding=null;
    }
    //log in
    public void login(){
        clearErrorMessage();

        //fields
        String email = binding.loginEmailInput.getText().toString().trim();
        String password = binding.loginPasswordInput.getText().toString();

        // quick validate
        if(email.isEmpty()){
            showErrorMessage(getString(R.string.sign_up_email_empty_error));
            return;
        }

        if(!Patterns.EMAIL_ADDRESS.matcher(email).matches()){
            showErrorMessage(getString(R.string.sign_up_email_invalid_error));
            return;
        }


        setLoading(true);

        auth.signInWithEmailAndPassword(email,password)
                .addOnSuccessListener(result ->{
                    if(binding==null) return;
                    setLoading(false);
                    onLoginDone();
                })
                .addOnFailureListener(error ->{
                    if(binding==null) return;
                    setLoading(false);
                    showErrorMessage(AuthErrors.toMessage(requireContext(), error));
                });

        //username is saved inside result !!
        //result.getUser().getDisplayName()

    }

    private void clearErrorMessage(){
        binding.loginErrorText.setText(""); //WAIT NOW IS VISIBLE
        binding.loginErrorText.setVisibility(View.GONE);
    }

    private void showErrorMessage(String message){
        binding.loginErrorText.setText(message);
        binding.loginErrorText.setVisibility(View.VISIBLE);
    }

    //SPINNER, a function for a spinner..Kotlin help
    private void setLoading(boolean loading){
        binding.loginButton.setEnabled(!loading);
        binding.loginButton.setText(loading ? "" : getString(R.string.log_in_CTA));
        binding.loginSpinner.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    //-> navigate
    private void onLoginDone(){
        if(binding==null) return; //? the view might be GONE ?.. ?
        setLoading(false);
        //to home action
        new Handler(Looper.getMainLooper()).postDelayed(()->{
            if(!isAdded()) return;
            NavHostFragment.findNavController(this).navigate(R.id.action_login_to_home);
        },300);
    }
}
