package com.uni.user.controller;

final class ApiExamples {
    private ApiExamples() {}

    static final String STANDING_BATCH_REQUEST = """
            {
              "updates": [
                {
                  "studentId": 1,
                  "standing": {"level": 1, "gpa": 3.3, "earnedHours": 3, "academicWarning": false}
                }
              ]
            }
            """;

    static final String ERROR_400 = "{\"status\":400,\"message\":\"Validation failed\",\"errors\":{}}";

    static final String ERROR_401 = "{\"status\":401,\"message\":\"Authentication required or token invalid\",\"errors\":{}}";

    static final String ERROR_403 = "{\"status\":403,\"message\":\"Access denied\",\"errors\":{}}";

    static final String ERROR_404 = "{\"status\":404,\"message\":\"Resource not found\",\"errors\":{}}";

    static final String ERROR_409 = "{\"status\":409,\"message\":\"Operation conflicts with current state\",\"errors\":{}}";

    static final String ERROR_503 = "{\"status\":503,\"message\":\"A required service is temporarily unavailable\",\"errors\":{}}";

    static final String REGISTER_REQUEST = """
            {
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "email": "student@example.com",
              "password": "ExamplePass123!",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025
            }
            """;

    static final String REGISTER_RESPONSE = """
            {
              "id": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "email": "student@example.com",
              "role": "STUDENT",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "phone": "+20 100 123 4567",
              "address": "12 University Road",
              "active": true
            }
            """;

    static final String LOGIN_REQUEST = "{\"email\":\"student1@uni.edu\",\"password\":\"Student@123\"}";

    static final String LOGIN_RESPONSE = "{\"token\":\"<jwt>\",\"userId\":1,\"role\":\"STUDENT\",\"name\":\"Sam Student\"}";

    static final String ME_RESPONSE = """
            {
              "id": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "email": "student@example.com",
              "role": "STUDENT",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "phone": "+20 100 123 4567",
              "address": "12 University Road",
              "active": true
            }
            """;

    static final String UPDATE_ME_REQUEST = "{\"phone\":\"+20 100 123 4567\",\"address\":\"12 University Road\"}";

    static final String UPDATE_ME_RESPONSE = """
            {
              "id": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "email": "student@example.com",
              "role": "STUDENT",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "phone": "+20 100 123 4567",
              "address": "12 University Road",
              "active": true
            }
            """;

    static final String CREATE_REQUEST = """
            {
              "name": "Sam Student",
              "email": "student@example.com",
              "password": "ExamplePass123!",
              "role": "STUDENT",
              "studentCode": "DOC1001",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025
            }
            """;

    static final String CREATE_RESPONSE = """
            {
              "id": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "email": "student@example.com",
              "role": "STUDENT",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "phone": "+20 100 123 4567",
              "address": "12 University Road",
              "active": true
            }
            """;

    static final String LIST_RESPONSE = """
            [
              {
                "id": 1,
                "studentCode": "DOC1001",
                "name": "Sam Student",
                "email": "student@example.com",
                "role": "STUDENT",
                "studySystem": "MAINSTREAM",
                "admissionYear": 2025,
                "majorId": 1,
                "phone": "+20 100 123 4567",
                "address": "12 University Road",
                "active": true
              }
            ]
            """;

    static final String GET_RESPONSE = """
            {
              "id": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "email": "student@example.com",
              "role": "STUDENT",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "phone": "+20 100 123 4567",
              "address": "12 University Road",
              "active": true
            }
            """;

    static final String ACTIVE_REQUEST = "{\"active\":true}";

    static final String ACTIVE_RESPONSE = """
            {
              "id": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "email": "student@example.com",
              "role": "STUDENT",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "phone": "+20 100 123 4567",
              "address": "12 University Road",
              "active": true
            }
            """;

    static final String MAJOR_REQUEST = "{\"majorId\":1}";

    static final String MAJOR_RESPONSE = """
            {
              "id": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "email": "student@example.com",
              "role": "STUDENT",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "phone": "+20 100 123 4567",
              "address": "12 University Road",
              "active": true
            }
            """;

    static final String PUBLISH_REQUEST = "[{\"studentId\":1,\"majorId\":1}]";

    static final String MAJOR_AUDIT_RESPONSE = "[{\"id\":1,\"userId\":1,\"oldMajorId\":2,\"newMajorId\":1,\"changedBy\":2,\"changedAt\":\"2027-02-03T10:15:00\"}]";

    static final String ACADEMIC_INFO_RESPONSE = """
            {
              "userId": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "level": 1,
              "gpa": 3.4,
              "earnedHours": 3,
              "academicWarning": false,
              "active": true
            }
            """;

    static final String STANDING_REQUEST = "{\"level\":1,\"gpa\":3.4,\"earnedHours\":3,\"academicWarning\":false}";

    static final String STANDING_RESPONSE = """
            {
              "userId": 1,
              "studentCode": "DOC1001",
              "name": "Sam Student",
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "majorId": 1,
              "level": 1,
              "gpa": 3.4,
              "earnedHours": 3,
              "academicWarning": false,
              "active": true
            }
            """;
}
