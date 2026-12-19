package com.example.canaryrock.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;

import androidx.core.content.ContextCompat;

import java.util.Locale;

import lombok.NoArgsConstructor;
import lombok.NonNull;

//returns location as a STRING
@NoArgsConstructor
public final class getLocation { //returns boolean
    //WHICH location ? -> coarsr or sparse depending on permission
    public static boolean hasPermission(@NonNull Context context){
        boolean fineGrantedPermissions = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
        )== PackageManager.PERMISSION_GRANTED;

        //PATTERN to check permissions !!!

        boolean coarseGrantedPermissions = ContextCompat.checkSelfPermission(
                context,Manifest.permission.ACCESS_COARSE_LOCATION
        )== PackageManager.PERMISSION_GRANTED;

        //want EITHER
        return fineGrantedPermissions || coarseGrantedPermissions;
    }
    @NonNull
    public static String getLastLocationString(@NonNull Context ctx) {
        if (!hasPermission(ctx)) {
            return "Unknown";
        }

        LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            return "Unknown";
        }

        Location best = null;
        //location manager -> getLastKnownLocation

        for (String provider : lm.getProviders(true)) {
            try {
                Location loc = lm.getLastKnownLocation(provider);
                if (loc != null && (best == null || loc.getTime() > best.getTime())) {
                    best = loc;
                }
            } catch (SecurityException ignored) {
                //
            }
        }

        if (best == null) {
            return "Unknown";
        }

        return String.format(Locale.US, "%.5f, %.5f", best.getLatitude(), best.getLongitude());
    }

}
