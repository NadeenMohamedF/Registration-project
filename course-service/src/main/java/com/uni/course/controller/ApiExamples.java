package com.uni.course.controller;

final class ApiExamples {
    private ApiExamples() {}

    static final String ERROR_400 = "{\"status\":400,\"message\":\"Validation failed\",\"errors\":{}}";

    static final String ERROR_401 = "{\"status\":401,\"message\":\"Authentication required or token invalid\",\"errors\":{}}";

    static final String ERROR_403 = "{\"status\":403,\"message\":\"Access denied\",\"errors\":{}}";

    static final String ERROR_404 = "{\"status\":404,\"message\":\"Resource not found\",\"errors\":{}}";

    static final String ERROR_409 = "{\"status\":409,\"message\":\"Operation conflicts with current state\",\"errors\":{}}";

    static final String ERROR_503 = "{\"status\":503,\"message\":\"A required service is temporarily unavailable\",\"errors\":{}}";

    static final String SYSTEMS_RESPONSE = "[{\"id\":1,\"code\":\"MAINSTREAM\",\"specializationLevel\":3}]";

    static final String UPDATE_SYSTEM_REQUEST = "{\"specializationLevel\":3}";

    static final String UPDATE_SYSTEM_RESPONSE = "{\"id\":1,\"code\":\"MAINSTREAM\",\"specializationLevel\":3}";

    static final String MAJORS_RESPONSE = "[{\"id\":1,\"code\":\"CS\",\"name\":\"Computer Science\",\"active\":true}]";

    static final String MAJOR_RESPONSE = "{\"id\":1,\"code\":\"CS\",\"name\":\"Computer Science\",\"active\":true}";

    static final String CREATE_MAJOR_REQUEST = "{\"code\":\"CS\",\"name\":\"Computer Science\"}";

    static final String CREATE_MAJOR_RESPONSE = "{\"id\":1,\"code\":\"CS\",\"name\":\"Computer Science\",\"active\":true}";

    static final String UPDATE_MAJOR_REQUEST = "{\"code\":\"CS\",\"name\":\"Computer Science\"}";

    static final String UPDATE_MAJOR_RESPONSE = "{\"id\":1,\"code\":\"CS\",\"name\":\"Computer Science\",\"active\":true}";

    static final String COURSES_RESPONSE = "[{\"id\":1,\"code\":\"CS101\",\"name\":\"Programming I\",\"credits\":3,\"active\":true}]";

    static final String COURSE_RESPONSE = "{\"id\":1,\"code\":\"CS101\",\"name\":\"Programming I\",\"credits\":3,\"active\":true}";

    static final String CREATE_COURSE_REQUEST = "{\"code\":\"CS201\",\"name\":\"Data Structures\",\"credits\":3}";

    static final String CREATE_COURSE_RESPONSE = "{\"id\":1,\"code\":\"CS101\",\"name\":\"Programming I\",\"credits\":3,\"active\":true}";

    static final String UPDATE_COURSE_REQUEST = "{\"code\":\"CS201\",\"name\":\"Data Structures\",\"credits\":3}";

    static final String UPDATE_COURSE_RESPONSE = "{\"id\":1,\"code\":\"CS101\",\"name\":\"Programming I\",\"credits\":3,\"active\":true}";

    static final String PREREQUISITES_RESPONSE = "[1]";

    static final String SET_PREREQUISITES_REQUEST = "{\"prerequisiteIds\":[2]}";

    static final String SET_PREREQUISITES_RESPONSE = "[1]";

    static final String EDGES_RESPONSE = "[{\"courseId\":1,\"prerequisiteId\":2}]";

    static final String CURRICULUM_RESPONSE = """
            [
              {
                "id": 1,
                "courseId": 1,
                "courseCode": "CS101",
                "courseName": "Programming I",
                "credits": 3,
                "level": 1,
                "category": "FACULTY",
                "compulsory": true
              }
            ]
            """;

    static final String CHECK_RESPONSE = "{\"courseId\":1,\"inCurriculum\":true,\"requiresMajor\":false,\"level\":1}";

    static final String ADD_REQUEST = "{\"courseId\":1,\"level\":1,\"category\":\"FACULTY\",\"compulsory\":true}";

    static final String ADD_RESPONSE = """
            {
              "id": 1,
              "courseId": 1,
              "courseCode": "CS101",
              "courseName": "Programming I",
              "credits": 3,
              "level": 1,
              "category": "FACULTY",
              "compulsory": true
            }
            """;

}
