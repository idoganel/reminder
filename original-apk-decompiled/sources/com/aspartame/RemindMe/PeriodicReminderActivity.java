package com.aspartame.RemindMe;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import java.util.Calendar;

/* JADX INFO: loaded from: classes.dex */
public class PeriodicReminderActivity extends Activity {
    private static final String DEBUG_TAG = "PeriodicReminderActivity";
    public static final long INTERVAL_MONTHLY = -1;
    AlarmManager am;
    private Context context;
    private DBadapter dbAdapter;
    private long interval = 0;
    private SharedPreferences preferences;

    @Override // android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        Log.d(DEBUG_TAG, "Starting PeriodicReminderActivity");
        super.onCreate(savedInstanceState);
        this.context = getApplicationContext();
        this.preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        this.dbAdapter = new DBadapter(this);
        this.dbAdapter.open();
        long time = getIntent().getLongExtra(DBadapter.KEY_TIME, 0L);
        String desc = getIntent().getStringExtra("desc");
        this.interval = getIntent().getLongExtra(DBadapter.KEY_INTERVAL, 0L);
        if (time > 0) {
            setTitle("Edit periodic reminder");
        }
        createReminder(time, desc, this.interval);
    }

    private void createReminder(final long oldTime, String desc, long interval) {
        Log.d(DEBUG_TAG, "Starting createReminder");
        LayoutInflater li = (LayoutInflater) getSystemService("layout_inflater");
        final View createView = li.inflate(R.layout.new_periodic_reminder, (ViewGroup) null);
        final Calendar cal = Calendar.getInstance();
        if (oldTime > 0) {
            cal.setTimeInMillis(oldTime);
        } else {
            cal.set(13, 0);
        }
        final boolean is24HourClock = this.preferences.getBoolean(getResources().getString(R.string.preferences_clock_format), false);
        final TextView dateTextView = (TextView) createView.findViewById(R.id.new_periodic_reminder_date_label);
        final TextView timeTextView = (TextView) createView.findViewById(R.id.new_periodic_reminder_time_label);
        final TextView intervalTextView = (TextView) createView.findViewById(R.id.new_periodic_reminder_interval_label);
        int hour = cal.get(11);
        int minute = cal.get(12);
        String dateLabel = DateParser.formatDate(cal);
        String timeLabel = DateParser.parseTime(hour, minute, is24HourClock);
        String intervalLabel = "Set interval";
        if (interval > 0) {
            intervalLabel = DateParser.parseInterval(interval);
        }
        dateTextView.setText(dateLabel);
        timeTextView.setText(timeLabel);
        intervalTextView.setText(intervalLabel);
        EditText descView = (EditText) createView.findViewById(R.id.new_periodic_reminder_description);
        descView.setText(desc);
        final DatePickerDialog.OnDateSetListener dateSetListener = new DatePickerDialog.OnDateSetListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.1
            @Override // android.app.DatePickerDialog.OnDateSetListener
            public void onDateSet(DatePicker view, int mYear, int mMonth, int mDay) {
                cal.set(mYear, mMonth, mDay);
                String date = DateParser.formatDate(mYear, mMonth, mDay);
                dateTextView.setText(date);
            }
        };
        final TimePickerDialog.OnTimeSetListener timeSetListener = new TimePickerDialog.OnTimeSetListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.2
            @Override // android.app.TimePickerDialog.OnTimeSetListener
            public void onTimeSet(TimePicker view, int mHour, int mMinute) {
                cal.set(11, mHour);
                cal.set(12, mMinute);
                String formattedTime = DateParser.parseTime(mHour, mMinute, is24HourClock);
                timeTextView.setText(formattedTime);
            }
        };
        View dateView = createView.findViewById(R.id.new_periodic_reminder_date_view);
        dateView.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                DatePickerDialog dateDialog = new DatePickerDialog(PeriodicReminderActivity.this, dateSetListener, cal.get(1), cal.get(2), cal.get(5));
                dateDialog.setTitle("Choose date");
                Window window = dateDialog.getWindow();
                window.setFlags(4, 4);
                dateDialog.show();
            }
        });
        View timeView = createView.findViewById(R.id.new_periodic_reminder_time_view);
        timeView.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.4
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                TimePickerDialog timeDialog = new TimePickerDialog(PeriodicReminderActivity.this, timeSetListener, cal.get(11), cal.get(12), is24HourClock);
                Window window = timeDialog.getWindow();
                window.setFlags(4, 4);
                timeDialog.setTitle("Choose time");
                timeDialog.show();
            }
        });
        View intervalView = createView.findViewById(R.id.new_periodic_reminder_interval_view);
        intervalView.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.5
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                PeriodicReminderActivity.this.showIntervalPickerDialog(intervalTextView);
            }
        });
        Button submitButton = (Button) createView.findViewById(R.id.new_periodic_reminder_submit_button);
        submitButton.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.6
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                Log.d(PeriodicReminderActivity.DEBUG_TAG, "Clicked Set reminder");
                PeriodicReminderActivity.this.fuglyHack(createView, cal, oldTime);
            }
        });
        Button cancelButton = (Button) createView.findViewById(R.id.new_periodic_reminder_cancel_button);
        cancelButton.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.7
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                Log.d(PeriodicReminderActivity.DEBUG_TAG, "Cancelling new single reminder");
                PeriodicReminderActivity.this.setResult(0);
                PeriodicReminderActivity.this.finish();
            }
        });
        setContentView(createView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fuglyHack(View createView, Calendar cal, long oldTime) {
        if (this.interval != 0) {
            EditText descView = (EditText) createView.findViewById(R.id.new_periodic_reminder_description);
            String desc = descView.getText().toString();
            registerReminder(cal, desc, oldTime, this.interval);
            Log.d(DEBUG_TAG, "Reminder added to database");
            setResult(-1);
            finish();
            return;
        }
        showNoIntervalDialog();
    }

    private void showNoIntervalDialog() {
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        ad.setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.8
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
            }
        });
        AlertDialog warningDialog = ad.create();
        Window window = warningDialog.getWindow();
        window.setFlags(4, 4);
        warningDialog.setIcon(R.drawable.warning_32);
        warningDialog.setTitle("No interval set");
        warningDialog.setMessage("You must set an interval for the periodic reminder");
        warningDialog.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showIntervalPickerDialog(final TextView intervalTextView) {
        int id;
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        LayoutInflater li = (LayoutInflater) getSystemService("layout_inflater");
        View intervalView = li.inflate(R.layout.set_interval_view, (ViewGroup) null);
        final RadioGroup radioGroup = (RadioGroup) intervalView.findViewById(R.id.set_interval_radiogroup);
        final RadioButton customButton = (RadioButton) intervalView.findViewById(R.id.set_interval_option_custom);
        if (this.interval != 0) {
            String intervalStr = DateParser.parseInterval(this.interval);
            if (intervalStr.equals("Daily")) {
                id = R.id.set_interval_option_daily;
            } else if (intervalStr.equals("Weekly")) {
                id = R.id.set_interval_option_weekly;
            } else if (intervalStr.equals("Monthly")) {
                id = R.id.set_interval_option_monthly;
            } else {
                id = R.id.set_interval_option_custom;
                customButton.setText(DateParser.parseInterval(this.interval));
            }
            RadioButton checkedButton = (RadioButton) intervalView.findViewById(id);
            checkedButton.setChecked(true);
        }
        customButton.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.9
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                PeriodicReminderActivity.this.showCustomIntervalDialog(customButton);
            }
        });
        ad.setPositiveButton("Set", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.10
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
                int choice = radioGroup.getCheckedRadioButtonId();
                PeriodicReminderActivity.this.setInterval(choice);
                String text = DateParser.parseInterval(PeriodicReminderActivity.this.interval);
                intervalTextView.setText(text);
            }
        });
        ad.setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.11
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
            }
        });
        AlertDialog intervalDialog = ad.create();
        Window window = intervalDialog.getWindow();
        window.setFlags(4, 4);
        intervalDialog.setIcon(R.drawable.timer2_32);
        intervalDialog.setTitle("Set interval");
        intervalDialog.setView(intervalView);
        intervalDialog.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showCustomIntervalDialog(final RadioButton customButton) {
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        LayoutInflater li = (LayoutInflater) getSystemService("layout_inflater");
        View customView = li.inflate(R.layout.custom_interval_view, (ViewGroup) null);
        SeekBar dayBar = (SeekBar) customView.findViewById(R.id.custom_interval_day_seekbar);
        SeekBar hourBar = (SeekBar) customView.findViewById(R.id.custom_interval_hour_seekbar);
        final TextView dayValue = (TextView) customView.findViewById(R.id.custom_interval_day_label);
        final TextView hourValue = (TextView) customView.findViewById(R.id.custom_interval_hour_label);
        int[] values = DateParser.parseIntInterval(this.interval);
        if (values[0] < 0 || values[1] < 0) {
            dayBar.setProgress(0);
            hourBar.setProgress(0);
            dayValue.setText(Integer.toString(0));
            hourValue.setText(Integer.toString(0));
        } else {
            dayBar.setProgress(values[0]);
            hourBar.setProgress(values[1]);
            dayValue.setText(Integer.toString(values[0]));
            hourValue.setText(Integer.toString(values[1]));
        }
        final TextView dayLabel = (TextView) customView.findViewById(R.id.custom_interval_day_label_text);
        final TextView hourLabel = (TextView) customView.findViewById(R.id.custom_interval_hour_label_text);
        String text = values[0] != 1 ? " days" : " day";
        dayLabel.setText(text);
        String text2 = values[1] != 1 ? " hours" : " hour";
        hourLabel.setText(text2);
        SeekBar.OnSeekBarChangeListener onSeekBarProgress = new SeekBar.OnSeekBarChangeListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.12
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar s, int progress, boolean touch) {
                if (touch) {
                    if (s.getId() == R.id.custom_interval_day_seekbar) {
                        String text3 = progress != 1 ? " days" : " day";
                        dayValue.setText(Integer.toString(progress));
                        dayLabel.setText(text3);
                    }
                    if (s.getId() == R.id.custom_interval_hour_seekbar) {
                        String text4 = progress != 1 ? " hours" : " hour";
                        hourValue.setText(Integer.toString(progress));
                        hourLabel.setText(text4);
                    }
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar s) {
            }
        };
        dayBar.setOnSeekBarChangeListener(onSeekBarProgress);
        hourBar.setOnSeekBarChangeListener(onSeekBarProgress);
        ad.setPositiveButton("Set", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.13
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
                int days = Integer.valueOf(dayValue.getText().toString()).intValue();
                int hours = Integer.valueOf(hourValue.getText().toString()).intValue();
                PeriodicReminderActivity.this.interval = (((long) days) * 86400000) + (((long) hours) * 3600000);
                customButton.setText(DateParser.parseInterval(PeriodicReminderActivity.this.interval));
            }
        });
        ad.setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.PeriodicReminderActivity.14
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
            }
        });
        AlertDialog customDialog = ad.create();
        customDialog.setIcon(R.drawable.timer2_32);
        customDialog.setTitle("Set timer");
        customDialog.setView(customView);
        customDialog.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setInterval(int choice) {
        switch (choice) {
            case R.id.set_interval_option_daily /* 2131165227 */:
                this.interval = 86400000L;
                break;
            case R.id.set_interval_option_weekly /* 2131165228 */:
                this.interval = 604800000L;
                break;
            case R.id.set_interval_option_monthly /* 2131165229 */:
                this.interval = -1L;
                break;
        }
    }

    private void registerReminder(Calendar cal, String desc, long oldTime, long interval) {
        this.am = (AlarmManager) getSystemService("alarm");
        if (oldTime > 0) {
            PendingIntent oldIntent = newPendingIntent(oldTime, desc);
            this.am.cancel(oldIntent);
            int dbResult = this.dbAdapter.removePeriodicReminder(oldTime);
            Log.d(DEBUG_TAG, "Rescheduling reminder, deleting " + dbResult + " rows from database");
        }
        long newTime = cal.getTimeInMillis();
        while (this.dbAdapter.periodicReminderExists(newTime)) {
            Log.d(DEBUG_TAG, "in the loop: " + newTime);
            newTime++;
        }
        this.dbAdapter.insertPeriodicReminder(newTime, desc, interval);
        PendingIntent newIntent = newPendingIntent(newTime, desc);
        this.am.set(0, newTime, newIntent);
        boolean is24HourClock = this.preferences.getBoolean(getResources().getString(R.string.preferences_clock_format), false);
        String timeStr = DateParser.parseTime(cal.get(11), cal.get(12), is24HourClock);
        String dateStr = DateParser.formatDate(cal);
        String text = oldTime == 0 ? "New periodic reminder scheduled for " + timeStr + " on " + dateStr + "." : "Periodic reminder rescheduled for " + timeStr + " on " + dateStr + ".";
        Toast toast = Toast.makeText(this, text, 1);
        toast.show();
    }

    private PendingIntent newPendingIntent(long time, String desc) {
        Intent intent = new Intent(ReminderReceiver.ACTION_PERIODIC_REMINDER);
        intent.setDataAndType(Uri.parse("foo" + time), "com.aspartame.RemindMe/foo_type");
        String soundUri = this.preferences.getString(getResources().getString(R.string.preferences_notification_sound), "default");
        boolean vibrate = this.preferences.getBoolean(getResources().getString(R.string.preferences_vibration), true);
        intent.putExtra("soundUri", soundUri);
        intent.putExtra("vibrate", vibrate);
        intent.putExtra("desc", desc);
        intent.putExtra(DBadapter.KEY_TIME, time);
        intent.putExtra("isRepeat", false);
        PendingIntent pIntent = PendingIntent.getBroadcast(getApplicationContext(), 0, intent, 134217728);
        return pIntent;
    }

    @Override // android.app.Activity
    public void onDestroy() {
        this.dbAdapter.close();
        super.onDestroy();
    }
}
