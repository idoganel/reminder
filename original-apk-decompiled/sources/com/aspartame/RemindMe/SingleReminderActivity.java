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
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import java.util.Calendar;

/* JADX INFO: loaded from: classes.dex */
public class SingleReminderActivity extends Activity {
    private static final String DEBUG_TAG = "SingleReminderActivity";
    private AlarmManager am;
    private Context context;
    private DBadapter dbAdapter;
    private SharedPreferences preferences;

    @Override // android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        Log.d(DEBUG_TAG, "Starting SingleReminderActivity");
        super.onCreate(savedInstanceState);
        this.context = getApplicationContext();
        this.preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        this.dbAdapter = new DBadapter(this);
        this.dbAdapter.open();
        long time = getIntent().getLongExtra(DBadapter.KEY_TIME, 0L);
        String desc = getIntent().getStringExtra("desc");
        if (time > 0) {
            setTitle("Edit reminder");
        }
        createReminder(time, desc);
    }

    private void createReminder(final long oldTime, String desc) {
        Log.d(DEBUG_TAG, "Starting createReminder");
        LayoutInflater li = (LayoutInflater) getSystemService("layout_inflater");
        final View createView = li.inflate(R.layout.new_single_reminder, (ViewGroup) null);
        final Calendar cal = Calendar.getInstance();
        if (oldTime > 0) {
            cal.setTimeInMillis(oldTime);
        } else {
            cal.set(13, 0);
        }
        final boolean is24HourClock = this.preferences.getBoolean(getResources().getString(R.string.preferences_clock_format), false);
        final TextView timerTextView = (TextView) createView.findViewById(R.id.new_reminder_timer_label);
        final TextView dateTextView = (TextView) createView.findViewById(R.id.new_reminder_date_label);
        final TextView timeTextView = (TextView) createView.findViewById(R.id.new_reminder_time_label);
        int hour = cal.get(11);
        int minute = cal.get(12);
        String dateLabel = DateParser.formatDate(cal);
        String timeLabel = DateParser.parseTime(hour, minute, is24HourClock);
        String timerLabel = "Set Timer";
        if (oldTime > 0) {
            int year = cal.get(1);
            int month = cal.get(2);
            int day = cal.get(5);
            timerLabel = DateParser.parseTimer(year, month, day, hour, minute);
        }
        timerTextView.setText(timerLabel);
        dateTextView.setText(dateLabel);
        timeTextView.setText(timeLabel);
        EditText descView = (EditText) createView.findViewById(R.id.new_reminder_description);
        descView.setText(desc);
        final DatePickerDialog.OnDateSetListener dateSetListener = new DatePickerDialog.OnDateSetListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.1
            @Override // android.app.DatePickerDialog.OnDateSetListener
            public void onDateSet(DatePicker view, int mYear, int mMonth, int mDay) {
                cal.set(mYear, mMonth, mDay);
                int mHour = cal.get(11);
                int mMinute = cal.get(12);
                String date = DateParser.formatDate(mYear, mMonth, mDay);
                String timerLabelText = DateParser.parseTimer(mYear, mMonth, mDay, mHour, mMinute);
                dateTextView.setText(date);
                timerTextView.setText(timerLabelText);
            }
        };
        final TimePickerDialog.OnTimeSetListener timeSetListener = new TimePickerDialog.OnTimeSetListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.2
            @Override // android.app.TimePickerDialog.OnTimeSetListener
            public void onTimeSet(TimePicker view, int mHour, int mMinute) {
                int mYear = cal.get(1);
                int mMonth = cal.get(2);
                int mDay = cal.get(5);
                cal.set(11, mHour);
                cal.set(12, mMinute);
                String formattedTime = DateParser.parseTime(mHour, mMinute, is24HourClock);
                String timerLabelText = DateParser.parseTimer(mYear, mMonth, mDay, mHour, mMinute);
                timeTextView.setText(formattedTime);
                timerTextView.setText(timerLabelText);
            }
        };
        View timerView = createView.findViewById(R.id.new_reminder_timer_view);
        timerView.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                SingleReminderActivity.this.showTimerPickerDialog(cal, is24HourClock, dateTextView, timeTextView, timerTextView);
            }
        });
        View dateView = createView.findViewById(R.id.new_reminder_date_view);
        dateView.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.4
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                DatePickerDialog dateDialog = new DatePickerDialog(SingleReminderActivity.this, dateSetListener, cal.get(1), cal.get(2), cal.get(5));
                Window window = dateDialog.getWindow();
                window.setFlags(4, 4);
                dateDialog.setTitle("Choose date");
                dateDialog.show();
            }
        });
        View timeView = createView.findViewById(R.id.new_reminder_time_view);
        timeView.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.5
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                TimePickerDialog timeDialog = new TimePickerDialog(SingleReminderActivity.this, timeSetListener, cal.get(11), cal.get(12), is24HourClock);
                Window window = timeDialog.getWindow();
                window.setFlags(4, 4);
                timeDialog.setTitle("Choose time");
                timeDialog.show();
            }
        });
        Button submitButton = (Button) createView.findViewById(R.id.new_reminder_submit_button);
        submitButton.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.6
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                Log.d(SingleReminderActivity.DEBUG_TAG, "Clicked Set reminder");
                EditText descView2 = (EditText) createView.findViewById(R.id.new_reminder_description);
                String desc2 = descView2.getText().toString();
                SingleReminderActivity.this.registerReminder(cal, desc2, oldTime);
                Log.d(SingleReminderActivity.DEBUG_TAG, "Reminder added to database");
                SingleReminderActivity.this.setResult(-1);
                SingleReminderActivity.this.finish();
            }
        });
        Button cancelButton = (Button) createView.findViewById(R.id.new_reminder_cancel_button);
        cancelButton.setOnClickListener(new View.OnClickListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.7
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                Log.d(SingleReminderActivity.DEBUG_TAG, "Cancelling new single reminder");
                SingleReminderActivity.this.setResult(0);
                SingleReminderActivity.this.finish();
            }
        });
        setContentView(createView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showTimerPickerDialog(final Calendar cal, final boolean is24HourClock, final TextView dateTextView, final TextView timeTextView, final TextView timerLabel) {
        AlertDialog.Builder ad = new AlertDialog.Builder(this);
        int year = cal.get(1);
        int month = cal.get(2);
        int day = cal.get(5);
        int hour = cal.get(11);
        int minute = cal.get(12);
        LayoutInflater li = (LayoutInflater) getSystemService("layout_inflater");
        View timerView = li.inflate(R.layout.timer_view, (ViewGroup) null);
        SeekBar hourBar = (SeekBar) timerView.findViewById(R.id.timer_hour_seekbar);
        SeekBar minuteBar = (SeekBar) timerView.findViewById(R.id.timer_minute_seekbar);
        int[] time = DateParser.parseIntTimer(year, month, day, hour, minute);
        final TextView hourValue = (TextView) timerView.findViewById(R.id.timer_hour_label);
        final TextView minuteValue = (TextView) timerView.findViewById(R.id.timer_minute_label);
        if (time[0] < 0 || time[1] < 0) {
            hourBar.setProgress(0);
            minuteBar.setProgress(0);
            hourValue.setText(Integer.toString(0));
            minuteValue.setText(Integer.toString(0));
        } else {
            hourBar.setProgress(time[0]);
            minuteBar.setProgress(time[1]);
            hourValue.setText(Integer.toString(time[0]));
            minuteValue.setText(Integer.toString(time[1]));
        }
        final TextView hourLabel = (TextView) timerView.findViewById(R.id.timer_hour_label_text);
        final TextView minuteLabel = (TextView) timerView.findViewById(R.id.timer_minute_label_text);
        String text = time[0] != 1 ? " hours" : " hour";
        hourLabel.setText(text);
        String text2 = time[1] != 1 ? " minutes" : " minute";
        minuteLabel.setText(text2);
        SeekBar.OnSeekBarChangeListener onSeekBarProgress = new SeekBar.OnSeekBarChangeListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.8
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar s, int progress, boolean touch) {
                if (touch) {
                    if (s.getId() == R.id.timer_hour_seekbar) {
                        String text3 = progress != 1 ? " hours" : " hour";
                        hourValue.setText(Integer.toString(progress));
                        hourLabel.setText(text3);
                    }
                    if (s.getId() == R.id.timer_minute_seekbar) {
                        String text4 = progress != 1 ? " minutes" : " minute";
                        minuteValue.setText(Integer.toString(progress));
                        minuteLabel.setText(text4);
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
        hourBar.setOnSeekBarChangeListener(onSeekBarProgress);
        minuteBar.setOnSeekBarChangeListener(onSeekBarProgress);
        ad.setPositiveButton("Set", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.9
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
                int timerHours = Integer.valueOf(hourValue.getText().toString()).intValue();
                int timerMinutes = Integer.valueOf(minuteValue.getText().toString()).intValue();
                long millis = System.currentTimeMillis() + ((long) (timerHours * 60 * 60 * 1000)) + ((long) (timerMinutes * 60 * 1000));
                cal.setTimeInMillis(millis);
                String date = DateParser.formatDate(cal);
                String time2 = DateParser.parseTime(cal.get(11), cal.get(12), is24HourClock);
                dateTextView.setText(date);
                timeTextView.setText(time2);
                timerLabel.setText(DateParser.parseTimer(timerHours, timerMinutes));
            }
        });
        ad.setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: com.aspartame.RemindMe.SingleReminderActivity.10
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int arg1) {
                if (!timerLabel.getText().toString().equals("Set timer")) {
                    int timerHours = Integer.valueOf(hourValue.getText().toString()).intValue();
                    int timerMinutes = Integer.valueOf(minuteValue.getText().toString()).intValue();
                    timerLabel.setText(DateParser.parseTimer(timerHours, timerMinutes));
                }
            }
        });
        AlertDialog timerDialog = ad.create();
        Window window = timerDialog.getWindow();
        window.setFlags(4, 4);
        timerDialog.setIcon(R.drawable.timer2_32);
        timerDialog.setTitle("Set timer");
        timerDialog.setView(timerView);
        timerDialog.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerReminder(Calendar cal, String desc, long oldTime) {
        this.am = (AlarmManager) getSystemService("alarm");
        if (oldTime > 0) {
            PendingIntent oldIntent = newPendingIntent(oldTime, desc);
            this.am.cancel(oldIntent);
            int dbResult = this.dbAdapter.removeSingleReminder(oldTime);
            Log.d(DEBUG_TAG, "Rescheduling reminder, deleting " + dbResult + " rows from database");
        }
        long newTime = cal.getTimeInMillis();
        while (this.dbAdapter.singleReminderExists(newTime)) {
            Log.d(DEBUG_TAG, "in the loop: " + newTime);
            newTime++;
        }
        this.dbAdapter.insertSingleReminder(newTime, desc);
        PendingIntent newIntent = newPendingIntent(newTime, desc);
        this.am.set(0, newTime, newIntent);
        boolean is24HourClock = this.preferences.getBoolean(getResources().getString(R.string.preferences_clock_format), false);
        String timeStr = DateParser.parseTime(cal.get(11), cal.get(12), is24HourClock);
        String dateStr = DateParser.formatDate(cal);
        String text = oldTime == 0 ? "New reminder scheduled for " + timeStr + " on " + dateStr + "." : "Reminder rescheduled for " + timeStr + " on " + dateStr + ".";
        Toast toast = Toast.makeText(this, text, 1);
        toast.show();
    }

    private PendingIntent newPendingIntent(long time, String desc) {
        Intent intent = new Intent(ReminderReceiver.ACTION_SINGLE_REMINDER);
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
