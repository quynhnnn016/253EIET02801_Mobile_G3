package com.group3.lostnfoundapplication;

import android.app.Application;
import android.content.Context;

public class MyApplication extends Application {

    private static Context appContext;

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = getApplicationContext();
        // Re-apply the saved light/dark theme before any activity is created.
        com.group3.lostnfoundapplication.utils.ThemeUtils.applySaved(this);
        com.group3.lostnfoundapplication.network.ApiClient.init(this);
        // FCM: notification channel + subscribe topic broadcast-all.
        // Both silently no-op when the build has no google-services.json.
        com.group3.lostnfoundapplication.utils.FcmUtils.ensureNotificationChannel(this);
        com.group3.lostnfoundapplication.utils.FcmUtils.subscribeToBroadcastTopic(this);
    }

    public static Context getAppContext() {
        return appContext;
    }
}
