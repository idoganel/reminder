package com.aspartame.RemindMe;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;

/* JADX INFO: loaded from: classes.dex */
public class RemindMe extends Activity {
    private static final String DEBUG_TAG = "RemindMe";
    public static final int EDIT_PERIODIC_REMINDER = 3;
    public static final int EDIT_SINGLE_REMINDER = 2;
    private static final int MENU_ITEM_ABOUT = 3;
    private static final int MENU_ITEM_HELP = 2;
    private static final int MENU_ITEM_SETTINGS = 1;
    public static final int NEW_PERIODIC_REMINDER = 1;
    public static final int NEW_SINGLE_REMINDER = 0;
    private ArrayList<Reminder> activeReminders = new ArrayList<>();
    private AlarmManager am;
    private Context context;
    private DBadapter dbAdapter;
    private SharedPreferences preferences;

    @Override // android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.context = getApplicationContext();
        this.preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        this.dbAdapter = new DBadapter(this);
        this.dbAdapter.open();
        if (ReminderService.nm != null) {
            Log.d(DEBUG_TAG, "in onCreate(), canceling notification");
            Intent intent = getIntent();
            int notificationId = intent.getIntExtra("notificationId", -1);
            Log.d(DEBUG_TAG, "in onCreate(), notificationId: " + notificationId);
            if (notificationId >= 0) {
                ReminderService.nm.cancel(notificationId);
                showExpiredDialog(intent);
            }
        }
        setupView();
    }

    @Override // android.app.Activity
    public void onResume() {
        super.onResume();
        setupView();
    }

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        MenuItem menuItem = menu.add(0, 1, 0, R.string.settings);
        menuItem.setIcon(R.drawable.settings_32);
        MenuItem menuItem2 = menu.add(0, 2, 0, R.string.help);
        menuItem2.setIcon(R.drawable.help_32);
        MenuItem menuItem3 = menu.add(0, 3, 0, R.string.about);
        menuItem3.setIcon(R.drawable.about_32);
        return true;
    }

    @Override // android.app.Activity
    public boolean onOptionsItemSelected(MenuItem item) {
        super.onOptionsItemSelected(item);
        if (item.getItemId() == 1) {
            Intent intent = new Intent(this.context, (Class<?>) SettingsActivity.class);
            startActivity(intent);
        }
        if (item.getItemId() == 2) {
            showHelpDialog();
        }
        if (item.getItemId() == 3) {
            showAboutDialog();
        }
        return true;
    }

    private void showAboutDialog() {
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        final AlertDialog aboutDialog = ad.create();
        LayoutInflater li = (LayoutInflater) getSystemService("layout_inflater");
        View aboutView = li.inflate(R.layout.about, (ViewGroup) null);
        Window window = aboutDialog.getWindow();
        window.setFlags(4, 4);
        aboutDialog.setIcon(R.drawable.about_32);
        aboutDialog.setTitle("About RemindMe");
        aboutDialog.setView(aboutView);
        LinearLayout aboutLayout = (LinearLayout) aboutView.findViewById(R.id.about_layout);
        aboutLayout.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.RemindMe.1
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                Log.d(RemindMe.DEBUG_TAG, "dismiss aboutDialog");
                aboutDialog.dismiss();
            }
        });
        aboutDialog.show();
    }

    private void showHelpDialog() {
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        final AlertDialog helpDialog = ad.create();
        LayoutInflater li = (LayoutInflater) getSystemService("layout_inflater");
        View helpView = li.inflate(R.layout.help, (ViewGroup) null);
        helpDialog.setIcon(R.drawable.help_32);
        helpDialog.setTitle("How to use RemindMe");
        helpDialog.setView(helpView);
        Window window = helpDialog.getWindow();
        window.setFlags(4, 4);
        LinearLayout helpLayout = (LinearLayout) helpView.findViewById(R.id.help_layout);
        helpLayout.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.RemindMe.2
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                helpDialog.dismiss();
            }
        });
        helpDialog.show();
    }

    @Override // android.app.Activity, android.content.ComponentCallbacks
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) {
        if (ReminderService.nm != null) {
            Log.d(DEBUG_TAG, "in onNewIntent, canceling notification");
            int notificationId = intent.getIntExtra("notificationId", -1);
            Log.d(DEBUG_TAG, "in onNewIntent, notificationId: " + notificationId);
            if (notificationId >= 0) {
                ReminderService.nm.cancel(notificationId);
                showExpiredDialog(intent);
            }
        }
        setupView();
    }

    private void populateActiveRemindersList() {
        Cursor cursor = this.dbAdapter.getAllSingleRemindersCursor();
        startManagingCursor(cursor);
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
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setupView() {
        populateActiveRemindersList();
        LayoutInflater li = (LayoutInflater) getSystemService("layout_inflater");
        View mainView = li.inflate(R.layout.main, (ViewGroup) null);
        View newAlertView = mainView.findViewById(R.id.create_new_alert_view);
        newAlertView.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.RemindMe.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                Intent intent = new Intent(RemindMe.this.context, (Class<?>) SingleReminderActivity.class);
                intent.putExtra(DBadapter.KEY_TIME, 0L);
                intent.putExtra("desc", "");
                RemindMe.this.startActivityForResult(intent, 0);
            }
        });
        newAlertView.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.aspartame.RemindMe.RemindMe.4
            @Override // android.view.View.OnLongClickListener
            public boolean onLongClick(View view) {
                Intent intent = new Intent(RemindMe.this.context, (Class<?>) PeriodicReminderActivity.class);
                intent.putExtra(DBadapter.KEY_TIME, 0L);
                intent.putExtra("desc", "");
                intent.putExtra(DBadapter.KEY_INTERVAL, 0L);
                RemindMe.this.startActivityForResult(intent, 1);
                return true;
            }
        });
        LinearLayout activeRemindersLayout = (LinearLayout) mainView.findViewById(R.id.active_alerts_layout);
        TextView labelView = (TextView) mainView.findViewById(R.id.active_alerts_label_id);
        if (this.activeReminders.size() == 0) {
            labelView.setText("No pending reminders");
        }
        for (int i = 0; i < this.activeReminders.size(); i++) {
            View reminderView = li.inflate(R.layout.active_alert_view, (ViewGroup) null);
            String dateTime = String.valueOf(this.activeReminders.get(i).getTimeStr()) + " (" + this.activeReminders.get(i).getDateStr() + ")";
            if (this.activeReminders.get(i).getInterval() != 0) {
                TextView intervalView = (TextView) reminderView.findViewById(R.id.single_event_datetime_interval);
                String text = "Interval: " + DateParser.parseInterval(this.activeReminders.get(i).getInterval());
                intervalView.setText(text);
                intervalView.setVisibility(0);
            }
            TextView dateTimeView = (TextView) reminderView.findViewById(R.id.single_event_datetime);
            dateTimeView.setText(dateTime);
            if (!this.activeReminders.get(i).getDesc().equals("")) {
                TextView descView = (TextView) reminderView.findViewById(R.id.single_event_description);
                descView.setText(this.activeReminders.get(i).getDesc());
                descView.setVisibility(0);
            }
            if (this.activeReminders.get(i).getInterval() != 0) {
                ImageView imgView = (ImageView) reminderView.findViewById(R.id.single_event_icon);
                imgView.setImageDrawable(getResources().getDrawable(R.drawable.advertisment_periodic_32));
            }
            final int pos = i;
            reminderView.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.RemindMe.5
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    long time = ((Reminder) RemindMe.this.activeReminders.get(pos)).getTime();
                    String desc = ((Reminder) RemindMe.this.activeReminders.get(pos)).getDesc();
                    long interval = ((Reminder) RemindMe.this.activeReminders.get(pos)).getInterval();
                    RemindMe.this.showEditReminderDialog(time, desc, interval);
                }
            });
            activeRemindersLayout.addView(reminderView);
            View spaceView = li.inflate(R.layout.space, (ViewGroup) null);
            activeRemindersLayout.addView(spaceView);
        }
        setContentView(mainView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showEditReminderDialog(final long currentTime, final String desc, final long interval) {
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        ad.setPositiveButton("Edit", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.RemindMe.6
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
                if (interval != 0) {
                    Intent intent = new Intent(RemindMe.this.context, (Class<?>) PeriodicReminderActivity.class);
                    intent.putExtra(DBadapter.KEY_TIME, currentTime);
                    intent.putExtra("desc", desc);
                    intent.putExtra(DBadapter.KEY_INTERVAL, interval);
                    RemindMe.this.startActivityForResult(intent, 3);
                    return;
                }
                Intent intent2 = new Intent(RemindMe.this.context, (Class<?>) SingleReminderActivity.class);
                intent2.putExtra(DBadapter.KEY_TIME, currentTime);
                intent2.putExtra("desc", desc);
                RemindMe.this.startActivityForResult(intent2, 2);
            }
        });
        ad.setNegativeButton("Delete", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.RemindMe.7
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
                RemindMe.this.am = (AlarmManager) RemindMe.this.getSystemService("alarm");
                PendingIntent pIntent = RemindMe.this.newPendingIntent(currentTime, desc, interval);
                RemindMe.this.am.cancel(pIntent);
                if (interval != 0) {
                    RemindMe.this.dbAdapter.removePeriodicReminder(currentTime);
                } else {
                    RemindMe.this.dbAdapter.removeSingleReminder(currentTime);
                }
                RemindMe.this.setupView();
            }
        });
        AlertDialog confirmDialog = ad.create();
        Window window = confirmDialog.getWindow();
        window.setFlags(4, 4);
        confirmDialog.setIcon(R.drawable.advertisment_32);
        confirmDialog.setTitle(String.valueOf(getTimeStr(currentTime)) + " (" + getDateStr(currentTime) + ")");
        confirmDialog.setMessage(desc);
        confirmDialog.show();
    }

    @Override // android.app.Activity
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        switch (requestCode) {
            case DBadapter.SINGLE_REMINDER /* 0 */:
                if (resultCode == -1) {
                    Log.d(DEBUG_TAG, "New single reminder created");
                } else if (resultCode == 0) {
                    Log.d(DEBUG_TAG, "New single reminder canceled");
                }
                break;
            case 1:
                if (resultCode == -1) {
                    Log.d(DEBUG_TAG, "New periodic reminder created");
                } else if (resultCode == 0) {
                    Log.d(DEBUG_TAG, "New periodic reminder canceled");
                }
                break;
            case 2:
                if (resultCode == -1) {
                    Log.d(DEBUG_TAG, "Edited single reminder");
                } else if (resultCode == 0) {
                    Log.d(DEBUG_TAG, "Canceled editing of single reminder");
                }
                break;
            case 3:
                if (resultCode == -1) {
                    Log.d(DEBUG_TAG, "Edited periodic reminder");
                } else if (resultCode == 0) {
                    Log.d(DEBUG_TAG, "Canceled editing of periodic reminder");
                }
                break;
        }
    }

    private void showExpiredDialog(final Intent intent) {
        Log.d(DEBUG_TAG, "showExpiredDialog()");
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        final String desc = intent.getStringExtra("desc");
        final long time = intent.getLongExtra(DBadapter.KEY_TIME, 0L);
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(time);
        String dateStr = getDateStr(time);
        String timeStr = getTimeStr(time);
        if (time > 0) {
            ad.setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.RemindMe.8
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialog, int arg1) {
                    RemindMe.this.am = (AlarmManager) RemindMe.this.getSystemService("alarm");
                    PendingIntent pIntent = RemindMe.this.newSingleReminderPendingIntent(intent);
                    RemindMe.this.am.cancel(pIntent);
                    RemindMe.this.dbAdapter.removeSingleReminder(time);
                    RemindMe.this.setupView();
                }
            });
            if (intent.getStringExtra("type").equals("single")) {
                ad.setNegativeButton("Reschedule", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.RemindMe.9
                    @Override // android.content.DialogInterface.OnClickListener
                    public void onClick(DialogInterface dialog, int arg1) {
                        RemindMe.this.am = (AlarmManager) RemindMe.this.getSystemService("alarm");
                        PendingIntent pIntent = RemindMe.this.newSingleReminderPendingIntent(intent);
                        RemindMe.this.am.cancel(pIntent);
                        RemindMe.this.dbAdapter.removeSingleReminder(time);
                        Intent intent2 = new Intent(RemindMe.this.context, (Class<?>) SingleReminderActivity.class);
                        intent2.putExtra(DBadapter.KEY_TIME, time);
                        intent2.putExtra("desc", desc);
                        RemindMe.this.startActivityForResult(intent2, 0);
                    }
                });
            }
            AlertDialog confirmDialog = ad.create();
            Window window = confirmDialog.getWindow();
            window.setFlags(4, 4);
            if (intent.getStringExtra("type").equals("single")) {
                confirmDialog.setIcon(R.drawable.advertisment_32);
            } else {
                confirmDialog.setIcon(R.drawable.advertisment_periodic_32);
            }
            confirmDialog.setTitle(String.valueOf(timeStr) + " (" + dateStr + ")");
            confirmDialog.setMessage(desc);
            confirmDialog.show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public PendingIntent newSingleReminderPendingIntent(Intent intent) {
        String soundUri = intent.getStringExtra("soundUri");
        boolean vibrate = intent.getBooleanExtra("vibrate", true);
        String desc = intent.getStringExtra("desc");
        long time = intent.getLongExtra(DBadapter.KEY_TIME, 0L);
        boolean isRepeat = intent.getBooleanExtra("isRepeat", false);
        Intent newIntent = new Intent(ReminderReceiver.ACTION_SINGLE_REMINDER);
        newIntent.setDataAndType(Uri.parse("foo" + time), "com.aspartame.RemindMe/foo_type");
        newIntent.putExtra("soundUri", soundUri);
        newIntent.putExtra("vibrate", vibrate);
        newIntent.putExtra("desc", desc);
        newIntent.putExtra(DBadapter.KEY_TIME, time);
        newIntent.putExtra("isRepeat", isRepeat);
        PendingIntent pIntent = PendingIntent.getBroadcast(getApplicationContext(), 0, newIntent, 134217728);
        return pIntent;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public PendingIntent newPendingIntent(long time, String desc, long interval) {
        String action = interval == 0 ? ReminderReceiver.ACTION_SINGLE_REMINDER : ReminderReceiver.ACTION_PERIODIC_REMINDER;
        Intent newIntent = new Intent(action);
        newIntent.setDataAndType(Uri.parse("foo" + time), "com.aspartame.RemindMe/foo_type");
        newIntent.putExtra("desc", desc);
        newIntent.putExtra(DBadapter.KEY_TIME, time);
        if (interval == 0) {
            String soundUri = this.preferences.getString(getResources().getString(R.string.preferences_notification_sound), "default");
            boolean vibrate = this.preferences.getBoolean(getResources().getString(R.string.preferences_vibration), true);
            newIntent.putExtra("soundUri", soundUri);
            newIntent.putExtra("vibrate", vibrate);
            newIntent.putExtra("isRepeat", false);
        } else {
            newIntent.putExtra(DBadapter.KEY_INTERVAL, interval);
        }
        PendingIntent pIntent = PendingIntent.getBroadcast(getApplicationContext(), 0, newIntent, 134217728);
        return pIntent;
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

    @Override // android.app.Activity
    public void onDestroy() {
        this.dbAdapter.close();
        super.onDestroy();
    }
}
