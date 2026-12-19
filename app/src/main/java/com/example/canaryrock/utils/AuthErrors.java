package com.example.canaryrock.utils;

import android.content.Context;

import com.example.canaryrock.R;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

public final class AuthErrors {
    //FINAL IN JAVA -> no one can EXTEND IT !!!
    //all utility classes like that.. like Math
    private AuthErrors(){}
    //again java revision: otherwise java gives a public one by default
    //-> anyone can instantiate this class BUT it's all static methods..

    //Firebase Errors AUTH message sanitization
    //FIREBASE GIVES THE EXCEPTION NAMES YES -> instanceOf java
    public static String toMessage(Context context, Exception e) {
        if (e instanceof FirebaseNetworkException)
            return context.getString(R.string.error_network);
        if (e instanceof FirebaseAuthUserCollisionException)
            return context.getString(R.string.error_email_taken);
        if (e instanceof FirebaseAuthWeakPasswordException)
            return context.getString(R.string.error_password_weak);
        if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException)
            return context.getString(R.string.error_invalid_credentials);
        return context.getString(R.string.error_generic);
    }

    //WHY CONTEXT THO?
    //->this is class not a fragment, not an activity
    //-> has no access to strings in /res
}
