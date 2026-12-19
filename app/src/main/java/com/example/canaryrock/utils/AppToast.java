package com.example.canaryrock.utils;

import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import com.example.canaryrock.R;

import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class AppToast {
    private final TextView view;
    //Runnable = code packaged as an OBJECT !!
    //has the method : run() (no params, no return value)
    private final Runnable hideTask = this::hide;
    //inline -> EXCLUDED from the constructor ?!
    //also.. it needs a REFERENCE to the view object
    //OTHERWISE needs a helper method .. interesting

    public void show(String message){
        view.removeCallbacks(hideTask);
        //so.. a PENDING hide from another toast = CANCELED
        //schedules ones from earlier toasts
        /// TODO

        view.clearAnimation();
        view.setText(message);
        view.setVisibility(View.VISIBLE);
        view.startAnimation(AnimationUtils.loadAnimation(
                view.getContext(), R.anim.toast_in
        ));

        //schedule hiding
        view.postDelayed(hideTask,2000);

    }

    //BUT!  view.startAnimation -> cannot change the views's visibility to GONE !
    //so not the same..

    public void hide(){
        if (view.getVisibility() != View.VISIBLE) {
            return;
        }

        Animation out=AnimationUtils.loadAnimation(
                view.getContext(),R.anim.toast_out
        );
        //so setAnimationListener
        //has 3 required methods, need only onAnimationEnd here
        out.setAnimationListener(new Animation.AnimationListener() {
            @Override public void onAnimationStart(Animation a) {}
            @Override public void onAnimationRepeat(Animation a) {}
            @Override public void onAnimationEnd(Animation a) {
                view.setVisibility(View.GONE);
            }
        });
        view.startAnimation(out);
    }

}
