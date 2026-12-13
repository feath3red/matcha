package com.feath3red.matcha.fixture;

import android.app.Application;
import android.content.Context;

/** The startup method sits in a parent class, as it can in a real app. */
public class BaseApp extends Application {
    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
    }
}
