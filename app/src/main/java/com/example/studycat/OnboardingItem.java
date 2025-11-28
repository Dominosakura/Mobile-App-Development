package com.example.studycat;

public class OnboardingItem {
    private int imageResId;
    private String title;
    private String description;

    // Constructor
    public OnboardingItem(int imageResId, String title, String description) {
        this.imageResId = imageResId;
        this.title = title;
        this.description = description;
    }

    // Getter & Setter
    public int getImageResId() {
        return imageResId;
    }

    public void setImageResId(int imageResId) {
        this.imageResId = imageResId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    // toString() để debug
    @Override
    public String toString() {
        return "OnboardingItem{" +
                "imageResId=" + imageResId +
                ", title='" + title + '\'' +
                ", description='" + description + '\'' +
                '}';
    }
}
