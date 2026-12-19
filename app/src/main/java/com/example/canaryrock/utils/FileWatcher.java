package com.example.canaryrock.utils;


import android.content.Context;
import android.os.Build;
import android.os.FileObserver;
import android.util.Log;

import androidx.annotation.Nullable;



import java.io.File;
import java.util.HashMap;
import java.util.Map;

public final class FileWatcher {
    public interface OnAccess{
        void onAccess(String fileId,String app,String location);
    }

    private static final long DEBOUNCE = 2000; //MS
    private static final long WARMUP =3000; //MS

    private final Map<String, FileObserver> observers = new HashMap<>();
    private final Map<String, Long> lastEvent = new HashMap<>();
    private final OnAccess callback;

    private final Context context;


    //const
    public FileWatcher( Context context,OnAccess callback){
        this.callback = callback;
        this.context=context;
    }

    public void watch (String fileId,String path){
        if(observers.containsKey(fileId)) return; // ALREADY being watched

        final long startedAt = System.currentTimeMillis();

        FileObserver observer = new FileObserver(path, FileObserver.OPEN) {
            @Override
            public void onEvent(int event, @Nullable String ignored) {
                Log.d("RockWatch", "raw event=" + event + " for " + fileId);
                long now = System.currentTimeMillis();
                if(now - startedAt< WARMUP) return;

                Long last = lastEvent.get(fileId);
                if (last != null && now - last < DEBOUNCE) return;
                lastEvent.put(fileId, now);

                Log.d("RockWatch", "ACCESS COUNTED for " + fileId);
                //WHICH APP ?
                String app = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    app = ForegroundApp.probableApp(context);
                }
                Log.d("RockWatch", "probable app = " + app);

                //LOCATION OooOh
                String location = getLocation.getLastLocationString(context);
                callback.onAccess(fileId,app,location);
            }
        };

        observer.startWatching();
        observers.put(fileId,observer);

        Log.d("RockWatch", "watching " + path + " | total=" + observers.size());
        Log.d("RockWatch", "exists=" + new File(path).exists());
    }

    public void unwatch(String fileId){
        FileObserver observer = observers.remove(fileId);
        if(observer !=null) observer.stopWatching();
        lastEvent.remove(fileId);
    }

    public void stopAll() {
        for (FileObserver o : observers.values()) o.stopWatching();
        observers.clear();
        lastEvent.clear();
    }
}
