package com.example.studycat;

public class Reminder {
    private int id;
    private String title;
    private String time;
    private boolean isActive;

    public Reminder(int id, String title, String time, boolean isActive) {
        this.id = id;
        this.title = title;
        this.time = time;
        this.isActive = isActive;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getTime() { return time; }
    public boolean isActive() { return isActive; }

    public void setActive(boolean active) { isActive = active; }
}
