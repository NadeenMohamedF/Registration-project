package com.uni.registration.controller;

/** Example payloads for the OpenAPI contract. */
final class ApiExamples {
    private ApiExamples() {}

    static final String SYNC_INVOICE_REQUEST = "{\"studentId\":1,\"termId\":1}";

    static final String ERROR_400 = "{\"status\":400,\"message\":\"Validation failed\",\"errors\":{}}";

    static final String ERROR_401 = "{\"status\":401,\"message\":\"Authentication required or token invalid\",\"errors\":{}}";

    static final String ERROR_403 = "{\"status\":403,\"message\":\"Access denied\",\"errors\":{}}";

    static final String ERROR_404 = "{\"status\":404,\"message\":\"Resource not found\",\"errors\":{}}";

    static final String ERROR_409 = "{\"status\":409,\"message\":\"Operation conflicts with current state\",\"errors\":{}}";

    static final String ERROR_503 = "{\"status\":503,\"message\":\"A required service is temporarily unavailable\",\"errors\":{}}";

    static final String REGISTER_REQUEST = "{\"sectionId\":1}";

    static final String REGISTER_RESPONSE = """
            {
              "id": 1,
              "studentId": 1,
              "sectionId": 1,
              "termId": 1,
              "courseId": 1,
              "credits": 3,
              "status": "ENROLLED",
              "section": {
                "id": 1,
                "termId": 1,
                "courseId": 1,
                "courseCode": "CS101",
                "courseName": "Programming I",
                "credits": 3,
                "groupNumber": 1,
                "dayOfWeek": "MONDAY",
                "startTime": "09:00:00",
                "endTime": "11:00:00",
                "hall": "A101",
                "instructor": "Dr. Hassan",
                "capacity": 30
              },
              "createdAt": "2027-02-03T10:15:00"
            }
            """;

    static final String SWITCH_GROUP_REQUEST = "{\"targetSectionId\":2}";

    static final String SWITCH_GROUP_RESPONSE = """
            {
              "id": 1,
              "studentId": 1,
              "sectionId": 1,
              "termId": 1,
              "courseId": 1,
              "credits": 3,
              "status": "ENROLLED",
              "section": {
                "id": 1,
                "termId": 1,
                "courseId": 1,
                "courseCode": "CS101",
                "courseName": "Programming I",
                "credits": 3,
                "groupNumber": 1,
                "dayOfWeek": "MONDAY",
                "startTime": "09:00:00",
                "endTime": "11:00:00",
                "hall": "A101",
                "instructor": "Dr. Hassan",
                "capacity": 30
              },
              "createdAt": "2027-02-03T10:15:00"
            }
            """;

    static final String MINE_RESPONSE = """
            [
              {
                "id": 1,
                "studentId": 1,
                "sectionId": 1,
                "termId": 1,
                "courseId": 1,
                "credits": 3,
                "status": "ENROLLED",
                "section": {
                  "id": 1,
                  "termId": 1,
                  "courseId": 1,
                  "courseCode": "CS101",
                  "courseName": "Programming I",
                  "credits": 3,
                  "groupNumber": 1,
                  "dayOfWeek": "MONDAY",
                  "startTime": "09:00:00",
                  "endTime": "11:00:00",
                  "hall": "A101",
                  "instructor": "Dr. Hassan",
                  "capacity": 30
                },
                "createdAt": "2027-02-03T10:15:00"
              }
            ]
            """;

    static final String TIMETABLE_RESPONSE = """
            [
              {
                "dayOfWeek": "MONDAY",
                "startTime": "09:00:00",
                "endTime": "11:00:00",
                "courseCode": "CS101",
                "courseName": "Programming I",
                "groupNumber": 1,
                "hall": "A101",
                "instructor": "Dr. Hassan",
                "enrollmentId": 1
              }
            ]
            """;

    static final String SUMMARY_RESPONSE = """
            {
              "termId": 1,
              "enrolledCourses": 1,
              "waitlistedCourses": 0,
              "enrolledCredits": 3,
              "maxCredits": 21,
              "maxCourses": 7,
              "academicWarning": false,
              "courseCap": 7
            }
            """;

    static final String ELIGIBLE_RESPONSE = """
            [
              {
                "section": {
                  "id": 1,
                  "termId": 1,
                  "courseId": 1,
                  "courseCode": "CS101",
                  "courseName": "Programming I",
                  "credits": 3,
                  "groupNumber": 1,
                  "dayOfWeek": "MONDAY",
                  "startTime": "09:00:00",
                  "endTime": "11:00:00",
                  "hall": "A101",
                  "instructor": "Dr. Hassan",
                  "capacity": 30
                },
                "eligible": true,
                "seatsLeft": 29
              }
            ]
            """;

    static final String ENROLLMENTS_RESPONSE = "[{\"id\":1,\"studentId\":1,\"sectionId\":1,\"termId\":1,\"courseId\":1,\"credits\":3,\"status\":\"ENROLLED\"}]";

    static final String AUDIT_RESPONSE = """
            [
              {
                "id": 1,
                "action": "REGISTER",
                "studentId": 1,
                "actorId": 1,
                "sectionId": 1,
                "termId": 1,
                "details": "CS101",
                "at": "2027-02-03T10:15:00"
              }
            ]
            """;
}
