package com.uni.course.model;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum Category {
    UNIVERSITY, FACULTY, MAJOR, ELECTIVE;

    @JsonCreator
    public static Category fromJson(String name) {
        return "COLLEGE".equals(name) ? FACULTY : valueOf(name);
    }
}
