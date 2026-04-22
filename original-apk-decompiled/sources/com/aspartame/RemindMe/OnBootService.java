package com.aspartame.RemindMe;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.util.Log;
import java.util.ArrayList;
import java.util.Calendar;

/* JADX INFO: loaded from: classes.dex */
public class OnBootService extends Service {
    public static final String DEBUG_TAG = "OnBootService";
    private ArrayList<Reminder> activeReminders = new ArrayList<>();
    private DBadapter dbAdapter;
    private String desc;
    private SharedPreferences preferences;
    private long time;
    private String type;

    @Override // android.app.Service
    public void onCreate() {
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onStart(Intent intent, int startId) {
        this.preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        this.dbAdapter = new DBadapter(this);
        this.dbAdapter.open();
        Log.d(DEBUG_TAG, "OnBootService.onStart()");
        populateActiveAlertsList();
        Log.d(DEBUG_TAG, "activeReminders.size(): " + this.activeReminders.size());
        for (int i = 0; i < this.activeReminders.size(); i++) {
            this.time = this.activeReminders.get(i).getTime();
            this.desc = this.activeReminders.get(i).getDesc();
            this.type = this.activeReminders.get(i).getInterval() == 0 ? "single" : "periodic";
            PendingIntent pIntent = newPendingIntent(this.time, this.desc, this.type);
            AlarmManager am = (AlarmManager) getSystemService("alarm");
            am.set(0, this.time, pIntent);
            Log.d(DEBUG_TAG, "Alarm set for " + this.time);
        }
        onDestroy();
    }

    private PendingIntent newPendingIntent(long time, String desc, String type) {
        String actionType = type.equals("single") ? ReminderReceiver.ACTION_SINGLE_REMINDER : ReminderReceiver.ACTION_PERIODIC_REMINDER;
        Intent intent = new Intent(actionType);
        intent.setDataAndType(Uri.parse("foo" + time), "com.aspartame.RemindMe/foo_type");
        Log.d(DEBUG_TAG, intent.getDataString());
        String soundUri = this.preferences.getString(getResources().getString(R.string.preferences_notification_sound), "default");
        boolean vibrate = this.preferences.getBoolean(getResources().getString(R.string.preferences_vibration), true);
        intent.putExtra("soundUri", soundUri);
        intent.putExtra("vibrate", vibrate);
        intent.putExtra("desc", desc);
        intent.putExtra(DBadapter.KEY_TIME, time);
        intent.putExtra("isRepeat", true);
        PendingIntent pIntent = PendingIntent.getBroadcast(getApplicationContext(), 0, intent, 134217728);
        return pIntent;
    }

    private void populateActiveAlertsList() {
        Cursor cursor = this.dbAdapter.getAllSingleRemindersCursor();
        cursor.requery();
        this.activeReminders.clear();
        if (cursor.moveToFirst()) {
            do {
                String desc = cursor.getString(2);
                long time = cursor.getLong(1);
                String dateStr = getDateStr(time);
                String timeStr = getTimeStr(time);
                Reminder reminder = new Reminder(desc, time, 0L, dateStr, timeStr);
                this.activeReminders.add(reminder);
            } while (cursor.moveToNext());
        }
        Cursor cursor2 = this.dbAdapter.getAllPeriodicRemindersCursor();
        cursor2.requery();
        if (cursor2.moveToFirst()) {
            do {
                String desc2 = cursor2.getString(2);
                long time2 = cursor2.getLong(1);
                long interval = cursor2.getLong(3);
                String dateStr2 = getDateStr(time2);
                String timeStr2 = getTimeStr(time2);
                Reminder reminder2 = new Reminder(desc2, time2, interval, dateStr2, timeStr2);
                this.activeReminders.add(reminder2);
            } while (cursor2.moveToNext());
        }
        cursor2.close();
    }

    private String getDateStr(long time) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(time);
        return DateParser.formatDate(cal);
    }

    private String getTimeStr(long time) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(time);
        boolean is24HourClock = this.preferences.getBoolean(getResources().getString(R.string.preferences_clock_format), false);
        return DateParser.parseTime(cal.get(11), cal.get(12), is24HourClock);
    }

    @Override // android.app.Service
    public void onDestroy() {
        if (ReminderReceiver.wakeLock != null) {
            ReminderReceiver.wakeLock.release();
        }
        this.dbAdapter.close();
    }
}
