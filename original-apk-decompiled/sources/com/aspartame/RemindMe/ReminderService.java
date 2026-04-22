package com.aspartame.RemindMe;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.util.Log;
import java.util.Calendar;

/* JADX INFO: loaded from: classes.dex */
public class ReminderService extends Service {
    public static final String DEBUG_TAG = "ReminderService";
    private static final long INTERVAL_MONTHLY = -1;
    public static NotificationManager nm = null;
    private DBadapter dbAdapter;
    private SharedPreferences preferences;

    @Override // android.app.Service
    public void onCreate() {
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onStart(Intent intent, int startId) {
        long newTime;
        this.preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        this.dbAdapter = new DBadapter(this);
        this.dbAdapter.open();
        AlarmManager am = (AlarmManager) getSystemService("alarm");
        String soundUri = intent.getStringExtra("soundUri");
        boolean vibrate = intent.getBooleanExtra("vibrate", true);
        String desc = intent.getStringExtra("desc");
        long time = intent.getLongExtra(DBadapter.KEY_TIME, 0L);
        String type = intent.getStringExtra("type");
        boolean isRepeat = intent.getBooleanExtra("isRepeat", false);
        if (isRepeat && nm != null) {
            nm.cancel((int) time);
        }
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(time);
        int hour = cal.get(11);
        int minute = cal.get(12);
        boolean is24HourClock = this.preferences.getBoolean(getResources().getString(R.string.preferences_clock_format), false);
        String timeStr = DateParser.parseTime(hour, minute, is24HourClock);
        String notificationText = desc.equals("") ? "Reminder expired at " + timeStr : "Reminder: \"" + desc + "\" expired at " + timeStr;
        long when = System.currentTimeMillis();
        nm = (NotificationManager) getSystemService("notification");
        Notification notification = new Notification(R.drawable.advertisment_16, notificationText, when);
        int notificationId = (int) (2147483647L & time);
        Intent i = new Intent(this, (Class<?>) RemindMe.class);
        i.putExtra("notificationId", notificationId);
        i.putExtra("type", type);
        i.putExtra("soundUri", soundUri);
        i.putExtra("vibrate", vibrate);
        i.putExtra("desc", desc);
        i.putExtra(DBadapter.KEY_TIME, time);
        i.putExtra("isRepeat", isRepeat);
        i.setData(Uri.parse("foo" + time));
        PendingIntent pIntent = PendingIntent.getActivity(getApplicationContext(), 0, i, 0);
        String title = "Today at " + timeStr;
        notification.setLatestEventInfo(this, title, desc, pIntent);
        if (vibrate) {
            notification.defaults |= 2;
        }
        if (soundUri.equals("default")) {
            notification.sound = Settings.System.DEFAULT_NOTIFICATION_URI;
        } else if (!soundUri.equals("")) {
            notification.sound = Uri.parse(soundUri);
        }
        Log.d("AlertService", "soundUri: " + soundUri);
        notification.ledARGB = -256;
        notification.ledOffMS = 1;
        notification.ledOnMS = 1;
        notification.flags |= 1;
        nm.notify(notificationId, notification);
        Log.d(DEBUG_TAG, "in ReminderService, notificationId: " + notificationId);
        String repeatIntervalString = this.preferences.getString(getResources().getString(R.string.preferences_repeat), "0");
        int repeatInterval = Integer.parseInt(repeatIntervalString);
        if (repeatInterval > 0) {
            PendingIntent repeatIntent = newPendingIntent(time, desc, "single");
            long repeatTime = System.currentTimeMillis() + ((long) (repeatInterval * 60 * 1000));
            am.set(0, repeatTime, repeatIntent);
        }
        if (type.equals("periodic")) {
            long interval = this.dbAdapter.getPeriodicReminderInterval(time);
            this.dbAdapter.removePeriodicReminder(time);
            if (interval != -1) {
                Log.d(DEBUG_TAG, "Periodic but not monthly");
                newTime = cal.getTimeInMillis() + interval;
            } else {
                Log.d(DEBUG_TAG, "Calculating new time");
                newTime = getNewTime(time);
                Log.d(DEBUG_TAG, "Calculated new time");
            }
            while (this.dbAdapter.periodicReminderExists(newTime)) {
                Log.d(DEBUG_TAG, "in the loop: " + newTime);
                newTime++;
            }
            this.dbAdapter.insertPeriodicReminder(newTime, desc, interval);
            PendingIntent newIntent = newPendingIntent(newTime, desc, "periodic");
            am.set(0, newTime, newIntent);
        }
        onDestroy();
    }

    private PendingIntent newPendingIntent(long time, String desc, String type) {
        Log.d(DEBUG_TAG, "Type: " + type);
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

    private long getNewTime(long time) {
        int month;
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(time);
        int year = calendar.get(1);
        int month2 = calendar.get(2);
        int day = calendar.get(5);
        int hour = calendar.get(11);
        int minute = calendar.get(12);
        if (month2 == 0 && day >= 29) {
            day = isLeapYear(year) ? 29 : 28;
            month = month2 + 1;
        } else if (day == 31 && (month2 == 2 || month2 == 4 || month2 == 7 || month2 == 9)) {
            day = 30;
            month = month2 + 1;
        } else if (month2 == 11) {
            month = month2 + 1;
            year++;
        } else {
            month = month2 + 1;
        }
        calendar.set(year, month, day, hour, minute);
        return calendar.getTimeInMillis();
    }

    private boolean isLeapYear(int year) {
        if (year % 4 == 0) {
            return year % 100 != 0 || year % 400 == 0;
        }
        return false;
    }

    @Override // android.app.Service
    public void onDestroy() {
        if (ReminderReceiver.wakeLock != null && ReminderReceiver.keyLock != null) {
            ReminderReceiver.wakeLock.release();
            ReminderReceiver.keyLock.reenableKeyguard();
        }
        this.dbAdapter.close();
    }
}
