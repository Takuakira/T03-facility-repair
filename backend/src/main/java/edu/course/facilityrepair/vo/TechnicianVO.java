package edu.course.facilityrepair.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class TechnicianVO {

    private Long id;
    private String username;
    private String displayName;
    private Long activeOrderCount;
    private Long categoryCompletedCount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Long getActiveOrderCount() {
        return activeOrderCount;
    }

    public void setActiveOrderCount(Long activeOrderCount) {
        this.activeOrderCount = activeOrderCount;
    }

    public Long getCategoryCompletedCount() {
        return categoryCompletedCount;
    }

    public void setCategoryCompletedCount(Long categoryCompletedCount) {
        this.categoryCompletedCount = categoryCompletedCount;
    }
}
