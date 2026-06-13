package com.group3.lostnfoundapplication;

import android.app.Application;
import android.content.Context;

public class MyApplication extends Application {

    private static Context appContext;

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = getApplicationContext();
        com.group3.lostnfoundapplication.network.ApiClient.init(this);
    }

    public static Context getAppContext() {
        return appContext;
    }
}
