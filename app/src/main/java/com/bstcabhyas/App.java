package com.bstcabhyas;

import android.app.Application;
import com.bstcabhyas.data.BankStore;

/** Starts reading the question bank in the background as soon as the app process starts. */
public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        BankStore.preload(this);
        com.bstcabhyas.alarm.Reminder.schedule(this);
    }
}
