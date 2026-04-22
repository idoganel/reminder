package com.aspartame.RemindMe;

/* JADX INFO: loaded from: classes.dex */
public class Reminder {
    private String dateStr;
    private String desc;
    private long interval;
    private long time;
    private String timeStr;

    public Reminder(String desc, long time, long interval, String dateStr, String timeStr) {
        this.interval = 0L;
        this.time = time;
        this.desc = desc;
        this.interval = interval;
        this.dateStr = dateStr;
        this.timeStr = timeStr;
    }

    public long getTime() {
        return this.time;
    }

    public String getDesc() {
        return this.desc;
    }

    public void setInterval(long interval) {
        this.interval = interval;
    }

    public long getInterval() {
        return this.interval;
    }

    public void setDateStr(String dateStr) {
        this.dateStr = dateStr;
    }

    public String getDateStr() {
        return this.dateStr;
    }

    public void setTimeStr(String timeStr) {
        this.timeStr = timeStr;
    }

    public String getTimeStr() {
        return this.timeStr;
    }
}
