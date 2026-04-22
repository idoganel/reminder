package com.aspartame.RemindMe;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

/* JADX INFO: loaded from: classes.dex */
public class DBadapter {
    private static final String DATABASE_NAME = "RemindMe20.db";
    private static final int DATABASE_VERSION = 1;
    private static final String DEBUG_TAG = "DBadapter";
    public static final int DESCRIPTION_COLUMN = 2;
    public static final int INTERVAL_COLUMN = 3;
    public static final String KEY_DESCRIPTION = "description";
    public static final String KEY_ID = "_id";
    public static final String KEY_INTERVAL = "interval";
    public static final String KEY_TIME = "time";
    public static final int PERIODIC_REMINDER = 1;
    public static final int SINGLE_REMINDER = 0;
    private static final String TABLE_PERIODIC_REMINDER = "periodicReminder";
    private static final String TABLE_SINGLE_REMINDER = "singleReminder";
    public static final int TIME_COLUMN = 1;
    private final Context context;
    private SQLiteDatabase db;
    private DBOpenHelper dbHelper;

    public DBadapter(Context context) {
        this.context = context;
        this.dbHelper = new DBOpenHelper(context, DATABASE_NAME, null, 1);
    }

    public void open() throws SQLiteException {
        try {
            this.db = this.dbHelper.getWritableDatabase();
        } catch (SQLiteException e) {
            this.db = this.dbHelper.getReadableDatabase();
        }
    }

    public void close() {
        this.db.close();
    }

    public long insertSingleReminder(Reminder singleReminder) {
        ContentValues cv = new ContentValues();
        cv.put(KEY_TIME, Long.valueOf(singleReminder.getTime()));
        cv.put(KEY_DESCRIPTION, singleReminder.getDesc());
        return this.db.insert(TABLE_SINGLE_REMINDER, null, cv);
    }

    public long insertSingleReminder(long newTime, String desc) {
        ContentValues cv = new ContentValues();
        cv.put(KEY_TIME, Long.valueOf(newTime));
        cv.put(KEY_DESCRIPTION, desc);
        return this.db.insert(TABLE_SINGLE_REMINDER, null, cv);
    }

    public boolean singleReminderExists(long time) {
        Cursor cursor = this.db.query(TABLE_SINGLE_REMINDER, new String[]{KEY_TIME}, "time=" + time, null, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public int removeSingleReminder(long time) {
        return this.db.delete(TABLE_SINGLE_REMINDER, "time=" + time, null);
    }

    public String getReminderDescription(long time, int type) {
        String desc = "";
        String table = type == 0 ? TABLE_SINGLE_REMINDER : TABLE_PERIODIC_REMINDER;
        Cursor cursor = this.db.query(table, new String[]{KEY_DESCRIPTION}, "time=" + time, null, null, null, null);
        if (cursor.getCount() == 1) {
            cursor.moveToFirst();
            desc = cursor.getString(2);
            Log.d(DEBUG_TAG, "getSingleReminderDescription returns: " + desc);
        } else {
            Log.d(DEBUG_TAG, "Error: getSingleReminderDescription returned more than one row");
        }
        cursor.close();
        return desc;
    }

    public Cursor getAllSingleRemindersCursor() {
        return this.db.query(TABLE_SINGLE_REMINDER, new String[]{KEY_ID, KEY_TIME, KEY_DESCRIPTION}, null, null, null, null, KEY_TIME);
    }

    public long insertPeriodicReminder(Reminder periodicReminder) {
        ContentValues cv = new ContentValues();
        cv.put(KEY_TIME, Long.valueOf(periodicReminder.getTime()));
        cv.put(KEY_DESCRIPTION, periodicReminder.getDesc());
        cv.put(KEY_INTERVAL, Long.valueOf(periodicReminder.getInterval()));
        return this.db.insert(TABLE_PERIODIC_REMINDER, null, cv);
    }

    public long insertPeriodicReminder(long newTime, String desc, long interval) {
        ContentValues cv = new ContentValues();
        cv.put(KEY_TIME, Long.valueOf(newTime));
        cv.put(KEY_DESCRIPTION, desc);
        cv.put(KEY_INTERVAL, Long.valueOf(interval));
        return this.db.insert(TABLE_PERIODIC_REMINDER, null, cv);
    }

    public boolean periodicReminderExists(long time) {
        Cursor cursor = this.db.query(TABLE_PERIODIC_REMINDER, new String[]{KEY_TIME}, "time=" + time, null, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public int removePeriodicReminder(long time) {
        return this.db.delete(TABLE_PERIODIC_REMINDER, "time=" + time, null);
    }

    public long getPeriodicReminderInterval(long time) {
        Cursor cursor = this.db.query(TABLE_PERIODIC_REMINDER, new String[]{KEY_INTERVAL}, "time=" + time, null, null, null, null);
        long interval = 0;
        if (cursor.getCount() == 1) {
            cursor.moveToFirst();
            interval = cursor.getLong(0);
        } else {
            Log.d(DEBUG_TAG, "Error: getPeriodicReminderInterval returned more than one row");
        }
        cursor.close();
        return interval;
    }

    public Cursor getAllPeriodicRemindersCursor() {
        return this.db.query(TABLE_PERIODIC_REMINDER, new String[]{KEY_ID, KEY_TIME, KEY_DESCRIPTION, KEY_INTERVAL}, null, null, null, null, KEY_TIME);
    }

    public void removeAllReminders() {
        this.dbHelper.onUpgrade(this.db, 1, 2);
    }

    private static class DBOpenHelper extends SQLiteOpenHelper {
        private static final String CREATE_TABLE_PERIODIC_REMINDER = "create table periodicReminder (_id integer primary key autoincrement, time long, description text not null, interval long);";
        private static final String CREATE_TABLE_SINGLE_REMINDER = "create table singleReminder (_id integer primary key autoincrement, time long, description text not null);";

        public DBOpenHelper(Context context, String name, SQLiteDatabase.CursorFactory factory, int version) {
            super(context, name, factory, version);
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onCreate(SQLiteDatabase _db) {
            _db.execSQL(CREATE_TABLE_SINGLE_REMINDER);
            _db.execSQL(CREATE_TABLE_PERIODIC_REMINDER);
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onUpgrade(SQLiteDatabase _db, int _oldVersion, int _newVersion) {
            _db.execSQL("DROP TABLE IF EXISTS singleReminder");
            _db.execSQL("DROP TABLE IF EXISTS periodicReminder");
            onCreate(_db);
        }
    }
}
