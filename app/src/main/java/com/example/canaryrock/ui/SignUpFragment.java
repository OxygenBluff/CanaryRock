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

import com.example.canaryrock.databinding.SignUpFragmentBinding;
import com.example.canaryrock.utils.AuthErrors;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.UserProfileChangeRequest;

public class SignUpFragment extends Fragment {
    //so .. in activity -> setContentView
    //BUT in a fragment -> return the view ?
    private SignUpFragmentBinding binding;

    //FIREBASE SINGLETONS !!
    private FirebaseAuth auth;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setEnterTransition(new MaterialFadeThrough());
        setExitTransition(new MaterialFadeThrough());
        //needs firebase here as well ?
        auth = FirebaseAuth.getInstance();
    }


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState
                             ){


        binding=SignUpFragmentBinding.inflate(inflater,container,false);
        //what's even going on ..
        //->INFLATE = reading the XML text -> BUILDING the actual layout objects
        //from it , the TextViews the LinearLayouts..

        //tool for that  = LayoutInflater
        //ViewGroup -> the PARENT of the view -> inflater needs it to compute layout width + height
        //Bundle ? -> saved previous state of the app OH rotating the app kills it remember..

        //ALSO.. inflating the layout -> gives the insante of the BIDNING !!



        //Log in Firebase finally
        binding.signUpButton.setOnClickListener(v->
                signUp());


        binding.LoginLink.setOnClickListener(v->
            NavHostFragment.findNavController(this)
                    .navigate(R.id.action_signup_to_login));
            return binding.getRoot();
            //METHOD ENDS now, this getRoot makes everything under it UNREACHABLE !!


    }

    @Override
    public void onDestroyView(){
            super.onDestroyView();// the top level view (Scroll View in this case)
            // it gets that + reference to every child, weird but ok
            binding=null; // is this good practice ?
    }

    //Sign Up
    public void signUp(){
        //ERRORS
        clearErrorMessage();

        //fields values
        String username = binding.usernameInput.getText().toString().trim();
        String email = binding.emailInput.getText().toString().trim();
        String password = binding.passwordInput.getText().toString();
        String confirmPassword =binding.retypePasswordInput.getText().toString();

        // quick validate
        if(username.isEmpty()){
            showErrorMessage(getString(R.string.sign_up_username_empty_error));
            //THIS IS JAVA NOT XML -> cannot do "@string/"
            return; //WHY ? -> do not continue the firebase calls.. the parent method stopping
        }
        if(!Patterns.EMAIL_ADDRESS.matcher(email).matches()){
            //well that's a mouthful but BUILT IN
            showErrorMessage(getString(R.string.sign_up_email_invalid_error));
            return;
        }
        if(password.length()<6){
            showErrorMessage(getString(R.string.sign_up_password_length_error));
            return;
        }
        if(!password.equals(confirmPassword)){
            showErrorMessage(getString(R.string.sign_up_password_matching_error));
            return;
        }

        setLoading(true);

        auth.createUserWithEmailAndPassword(email,password)
                .addOnSuccessListener(result ->{
                    if (binding == null || result.getUser() == null) return;

                    UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder()
                            .setDisplayName(username)
                            .build();

                    //storing the username for -> "Welcome back USERNAME"
                    result.getUser().updateProfile(profile)
                            .addOnCompleteListener(task ->
                                    onSignUpDone());
                })
                .addOnFailureListener(error ->{
                    if(binding==null) return;
                    setLoading(false);
                    showErrorMessage(AuthErrors.toMessage(requireContext(),error));

                });
    }

    private void clearErrorMessage(){
        binding.signUpErrorText.setText(""); //WAIT NOW IS VISIBLE
        binding.signUpErrorText.setVisibility(View.GONE);
    }

    private void showErrorMessage(String message){
        binding.signUpErrorText.setText(message);
        binding.signUpErrorText.setVisibility(View.VISIBLE);
    }

    //SPINNER, a function for a spiner..Kotlin help
    private void setLoading(boolean loading){
        binding.signUpButton.setEnabled(!loading);
        binding.signUpButton.setText(loading ? "" : getString(R.string.sign_up_CTA));
        binding.signUpSpinner.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    //-> navigate
    private void onSignUpDone(){
        if(binding==null) return; //? the view might be GONE ?.. ?
        setLoading(false);
        //to home action , with a small delay
        new Handler(Looper.getMainLooper()).postDelayed(()->{
            if(!isAdded()) return; //same as binding==null..
            //what is fragment is already gone after the delay
            NavHostFragment.findNavController(this).navigate(R.id.action_signup_to_home);
        },300);
    }

}
