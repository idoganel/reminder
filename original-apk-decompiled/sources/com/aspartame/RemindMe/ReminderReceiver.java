package com.aspartame.RemindMe;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.util.Log;
import android.widget.Toast;

/* JADX INFO: loaded from: classes.dex */
public class ReminderReceiver extends BroadcastReceiver {
    public static final String ACTION_PERIODIC_REMINDER = "com.aspartame.RemindMe.ACTION_PERIODIC_REMINDER";
    public static final String ACTION_SINGLE_REMINDER = "com.aspartame.RemindMe.ACTION_SINGLE_REMINDER";
    public static final String BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED";
    public static final String DEBUG_TAG = "ReminderReceiver";
    public static final String TAG = "WAKE_LOCK_TAG";
    public static PowerManager.WakeLock wakeLock = null;
    public static KeyguardManager.KeyguardLock keyLock = null;

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        Log.d(DEBUG_TAG, "Intent received");
        Log.d(DEBUG_TAG, "Action: " + intent.getAction());
        PowerManager pm = (PowerManager) context.getSystemService("power");
        if (intent.getAction().equals(ACTION_SINGLE_REMINDER) || intent.getAction().equals(ACTION_PERIODIC_REMINDER)) {
            wakeLock = pm.newWakeLock(805306394, TAG);
            wakeLock.acquire();
            KeyguardManager km = (KeyguardManager) context.getSystemService("keyguard");
            keyLock = km.newKeyguardLock(TAG);
            keyLock.disableKeyguard();
            String soundUri = intent.getStringExtra("soundUri");
            boolean vibrate = intent.getBooleanExtra("vibrate", true);
            String desc = intent.getStringExtra("desc");
            long time = intent.getLongExtra(DBadapter.KEY_TIME, 0L);
            boolean isRepeat = intent.getBooleanExtra("isRepeat", false);
            Intent i = new Intent(context, (Class<?>) ReminderService.class);
            i.putExtra("soundUri", soundUri);
            i.putExtra("vibrate", vibrate);
            i.putExtra("desc", desc);
            i.putExtra(DBadapter.KEY_TIME, time);
            i.putExtra("isRepeat", isRepeat);
            String type = intent.getAction().equals(ACTION_SINGLE_REMINDER) ? "single" : "periodic";
            i.putExtra("type", type);
            String preDesc = desc.equals("") ? "" : ": ";
            Toast.makeText(context, "RemindMe reminds you" + preDesc + desc, 1).show();
            context.startService(i);
            return;
        }
        if (intent.getAction().equals(BOOT_COMPLETED)) {
            context.startService(new Intent(context, (Class<?>) OnBootService.class));
        }
    }
}
