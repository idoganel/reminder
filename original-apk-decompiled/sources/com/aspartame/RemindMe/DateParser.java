package com.aspartame.RemindMe;

import android.util.Log;
import java.util.Calendar;

/* JADX INFO: loaded from: classes.dex */
public class DateParser {
    private static final String DEBUG_TAG = "DateParser";

    public static String formatDate(Calendar c) {
        int m = c.get(2);
        String month = getStrMonth(m);
        return String.valueOf(month) + " " + c.get(5) + ", " + c.get(1);
    }

    public static String formatDate(int y, int m, int d) {
        String month = getStrMonth(m);
        String day = d < 10 ? "0" + d : Integer.toString(d);
        return String.valueOf(month) + " " + day + ", " + y;
    }

    private static String getStrMonth(int m) {
        switch (m) {
            case DBadapter.SINGLE_REMINDER /* 0 */:
                return "Jan";
            case 1:
                return "Feb";
            case 2:
                return "Mar";
            case 3:
                return "Apr";
            case 4:
                return "May";
            case 5:
                return "Jun";
            case 6:
                return "Jul";
            case 7:
                return "Aug";
            case 8:
                return "Sep";
            case 9:
                return "Oct";
            case 10:
                return "Nov";
            case 11:
                return "Dec";
            default:
                return "";
        }
    }

    public static String parseTime(int hour, int minute, boolean is24HourClock) {
        String strMinute = minute < 10 ? "0" + minute : Integer.toString(minute);
        if (is24HourClock) {
            String strHour = hour < 10 ? "0" + hour : Integer.toString(hour);
            String result = String.valueOf(strHour) + ":" + strMinute;
            return result;
        }
        String amPm = hour < 12 ? "AM" : "PM";
        String strHour2 = (hour > 12 || hour == 0) ? Integer.toString((hour + 12) % 24) : Integer.toString(hour);
        String result2 = String.valueOf(strHour2) + ":" + strMinute + " " + amPm;
        return result2;
    }

    public static String parseTimer(int year, int month, int day, int hour, int min) {
        int[] time = getDiff(year, month, day, hour, min);
        return parseTimer(time[0], time[1]);
    }

    public static int[] parseIntTimer(int year, int month, int day, int hour, int min) {
        return getDiff(year, month, day, hour, min);
    }

    private static int[] getDiff(int year, int month, int day, int hour, int min) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, month, day, hour, min);
        long current = System.currentTimeMillis();
        long millis = cal.getTimeInMillis();
        double diff = millis - current;
        int diffMinutes = (int) Math.ceil(diff / 60000.0d);
        int hours = diffMinutes / 60;
        int minutes = diffMinutes % 60;
        return new int[]{hours, minutes};
    }

    public static String parseTimer(int h, int m) {
        if (h <= 0) {
            if (m <= 0) {
                return "Set timer";
            }
            String result = String.valueOf(m) + " min";
            return result;
        }
        if (h == 1) {
            if (m <= 0) {
                return "1 h";
            }
            String result2 = "1 h, " + m + " min";
            return result2;
        }
        if (m > 0) {
            String result3 = String.valueOf(h) + " h, " + m + " min";
            return result3;
        }
        String result4 = String.valueOf(h) + " h";
        return result4;
    }

    public static int[] parseIntInterval(long interval) {
        int diffHours = (int) (interval / 3600000);
        int days = diffHours / 24;
        int hours = diffHours % 24;
        return new int[]{days, hours};
    }

    public static String parseInterval(long interval) {
        String result;
        Log.d(DEBUG_TAG, "interval: " + interval);
        if (interval == 86400000) {
            return "Daily";
        }
        if (interval == 604800000) {
            return "Weekly";
        }
        if (interval == -1) {
            return "Monthly";
        }
        int diffHours = (int) (interval / 3600000);
        int days = diffHours / 24;
        int hours = diffHours % 24;
        if (days == 0) {
            if (hours == 0) {
                result = "Set interval";
            } else {
                result = hours == 1 ? String.valueOf(hours) + " hour" : String.valueOf(hours) + " hours";
            }
        } else if (days == 1) {
            if (hours == 0) {
                result = String.valueOf(days) + " day";
            } else {
                result = hours == 1 ? String.valueOf(days) + " day, " + hours + " hour" : String.valueOf(days) + " day, " + hours + " hours";
            }
        } else if (hours == 0) {
            result = String.valueOf(days) + " days";
        } else {
            result = hours == 1 ? String.valueOf(days) + " days, " + hours + "hour" : String.valueOf(days) + " days, " + hours + " hours";
        }
        return result;
    }
}
