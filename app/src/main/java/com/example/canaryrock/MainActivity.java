package com.example.canaryrock;

import android.animation.AnimatorInflater;
import android.content.Context;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.core.splashscreen.SplashScreen;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.canaryrock.utils.AppToast;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    //ONE singlleton toast
    private AppToast appToast;
    private TextView toastView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        //SPLASH SCREEN first
        SplashScreen.installSplashScreen(this);

        EdgeToEdge.enable(this);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        //toast
        TextView toastView = findViewById(R.id.toast_view);
        appToast = new AppToast(toastView);

        //Automatic navigation to home screen IF you already have a token saved on device


        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nac_host_fragment);

        NavController navController = navHost.getNavController();

        /*
        if (savedInstanceState == null) { // = a new fresh app , not after a rotation
            NavGraph graph = navController.getNavInflater().inflate(R.navigation.nav_graph);
            boolean loggedIn = FirebaseAuth.getInstance().getCurrentUser() != null;
            graph.setStartDestination(loggedIn ? R.id.homeFragment : R.id.loginFragment);
            navController.setGraph(graph);
        }

         */




        //only bottom padding = 0-> for navbar
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });


        //THE NAVBAR

        //so to add the tapping animation -> inflate it with the animator file here...
        //because the item is NOT a view, just a list
        BottomNavigationView bottomNavBar = findViewById(R.id.bottom_nav);

        Menu menu = bottomNavBar.getMenu();
        for(int i=0;i< menu.size();i++){
            View itemView = bottomNavBar.findViewById(menu.getItem(i).getItemId());
            if(itemView!=null){
                itemView.setStateListAnimator(
                        AnimatorInflater.loadStateListAnimator(this,R.animator.press_scale)
                );
            }
        }


        //now padding INSIDE the bottom nav bar itself !! -> give me none
        ViewCompat.setOnApplyWindowInsetsListener(bottomNavBar, (v, insets) -> {
            return insets;
        });




        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nac_host_fragment);

        if(navHostFragment!=null){

            BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
            NavigationUI.setupWithNavController(bottomNav, navController);

            //TO TOGGLE NAVBAR OFF in login + signup screens

            navController.addOnDestinationChangedListener((controller,destination,arguemnts)->{
                int id = destination.getId();

                if(id==R.id.loginFragment || id ==R.id.signUpFragment){
                    bottomNav.setVisibility(View.GONE);
                }else{
                    bottomNav.setVisibility(View.VISIBLE);
                }
            });


        }



    }
    //removing the focused cursor on each text input field when tapping outside it
    @Override
    public boolean dispatchTouchEvent(MotionEvent event){
        if(event.getAction()==MotionEvent.ACTION_DOWN){
            View focused = getCurrentFocus();

            if(focused instanceof EditText){
                Rect bounds = new Rect();
                focused.getGlobalVisibleRect(bounds);
                if(!bounds.contains((int) event.getRawX(),(int)event.getRawY())){
                    focused.clearFocus();

                    InputMethodManager inm=
                            (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    inm.hideSoftInputFromWindow(focused.getWindowToken(),0);
                }
            }
        }
        return super.dispatchTouchEvent(event);
    }
    //How this works ?
    //->dispatchTouchEvent sees EVERY TOUCH before any view sees it
    //finger down -> checks if view is EditText and OUTSIDE its bounds
    //->  clears the focus + hide keyboard


    //toast
    public void showToast(String message){
        if(appToast!=null){
            appToast.show(message);
        }
    }
    @Override
    protected void onDestroy() {
        if (toastView != null) {
            toastView.removeCallbacks(null);
            toastView.clearAnimation();
        }
        super.onDestroy();
    }


}