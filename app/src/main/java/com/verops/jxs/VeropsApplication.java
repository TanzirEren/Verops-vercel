package com.verops.jxs;

import android.app.Application;

public class VeropsApplication extends Application {
    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
        container.settingsStorage.applyTheme();
    }

    public AppContainer getContainer() {
        return container;
    }

    public static AppContainer from(android.content.Context context) {
        return ((VeropsApplication) context.getApplicationContext()).getContainer();
    }
}
