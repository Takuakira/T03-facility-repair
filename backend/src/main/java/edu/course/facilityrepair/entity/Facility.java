package edu.course.facilityrepair.entity;

public final class Facility {

    private Long id;
    private final long categoryId;
    private final String code;
    private final String name;
    private final String location;

    public Facility(long categoryId, String code, String name, String location) {
        this.categoryId = categoryId;
        this.code = code;
        this.name = name;
        this.location = location;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }
}
