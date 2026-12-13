package com.uni.schedule.controller;


final class ApiExamples {
    private ApiExamples() {}

    static final String ERROR_400 = "{\"status\":400,\"message\":\"Validation failed\",\"errors\":{}}";

    static final String ERROR_401 = "{\"status\":401,\"message\":\"Authentication required or token invalid\",\"errors\":{}}";

    static final String ERROR_403 = "{\"status\":403,\"message\":\"Access denied\",\"errors\":{}}";

    static final String ERROR_404 = "{\"status\":404,\"message\":\"Resource not found\",\"errors\":{}}";

    static final String ERROR_409 = "{\"status\":409,\"message\":\"Operation conflicts with current state\",\"errors\":{}}";

    static final String ERROR_503 = "{\"status\":503,\"message\":\"A required service is temporarily unavailable\",\"errors\":{}}";

    static final String CREATE_HALL_REQUEST = "{\"name\":\"Sam Student\",\"capacity\":30}";

    static final String CREATE_HALL_RESPONSE = "{\"id\":1,\"name\":\"Sam Student\",\"capacity\":30}";

    static final String HALLS_RESPONSE = "[{\"id\":1,\"name\":\"Sam Student\",\"capacity\":30}]";

    static final String CREATE_EXAM_REQUEST = "{\"termId\":1,\"courseId\":1,\"examDate\":\"2027-06-12\",\"startTime\":\"09:00:00\",\"endTime\":\"11:00:00\"}";

    static final String CREATE_EXAM_RESPONSE = """
            {
              "id": 1,
              "termId": 1,
              "courseId": 1,
              "courseCode": "CS101",
              "examDate": "2027-06-12",
              "startTime": "09:00:00",
              "endTime": "11:00:00"
            }
            """;

    static final String EXAMS_RESPONSE = """
            [
              {
                "id": 1,
                "termId": 1,
                "courseId": 1,
                "courseCode": "CS101",
                "examDate": "2027-06-12",
                "startTime": "09:00:00",
                "endTime": "11:00:00"
              }
            ]
            """;

    static final String ALLOCATE_RESPONSE = """
            [
              {
                "id": 1,
                "examId": 1,
                "studentId": 1,
                "hallId": 1,
                "hallName": "Main Hall",
                "seatNo": 12,
                "status": "ASSIGNED"
              }
            ]
            """;

    static final String SEATS_RESPONSE = """
            [
              {
                "id": 1,
                "examId": 1,
                "studentId": 1,
                "hallId": 1,
                "hallName": "Main Hall",
                "seatNo": 12,
                "status": "ASSIGNED"
              }
            ]
            """;

    static final String MINE_RESPONSE = """
            [
              {
                "exam": {
                  "id": 1,
                  "termId": 1,
                  "courseId": 1,
                  "courseCode": "CS101",
                  "examDate": "2027-06-12",
                  "startTime": "09:00:00",
                  "endTime": "11:00:00"
                },
                "status": "ASSIGNED",
                "hallName": "Main Hall",
                "seatNo": 12
              }
            ]
            """;

    static final String CREATE_1_REQUEST = """
            {
              "termId": 1,
              "courseId": 1,
              "groupNumber": 1,
              "dayOfWeek": "MONDAY",
              "startTime": "09:00:00",
              "endTime": "11:00:00",
              "hall": "A101",
              "instructor": "Dr. Hassan",
              "capacity": 30
            }
            """;

    static final String CREATE_1_RESPONSE = """
            {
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
            }
            """;

    static final String UPDATE_1_REQUEST = """
            {
              "termId": 1,
              "courseId": 1,
              "groupNumber": 1,
              "dayOfWeek": "MONDAY",
              "startTime": "09:00:00",
              "endTime": "11:00:00",
              "hall": "A101",
              "instructor": "Dr. Hassan",
              "capacity": 30
            }
            """;

    static final String UPDATE_1_RESPONSE = """
            {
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
            }
            """;

    static final String GET_1_RESPONSE = """
            {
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
            }
            """;

    static final String LIST_1_RESPONSE = """
            [
              {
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
              }
            ]
            """;

    static final String CREATE_REQUEST = """
            {
              "name": "Spring 2027",
              "startDate": "2027-02-01",
              "endDate": "2027-06-30",
              "registrationDeadline": "2027-02-20T23:59:00",
              "dropDeadline": "2027-03-10T23:59:00",
              "groupChangeDeadline": "2027-03-10T23:59:00"
            }
            """;

    static final String CREATE_RESPONSE = """
            {
              "id": 1,
              "name": "Spring 2027",
              "status": "PLANNED",
              "startDate": "2027-02-01",
              "endDate": "2027-06-30",
              "registrationDeadline": "2027-02-20T23:59:00",
              "dropDeadline": "2027-03-10T23:59:00",
              "groupChangeDeadline": "2027-03-10T23:59:00"
            }
            """;

    static final String UPDATE_REQUEST = """
            {
              "name": "Spring 2027",
              "startDate": "2027-02-01",
              "endDate": "2027-06-30",
              "registrationDeadline": "2027-02-20T23:59:00",
              "dropDeadline": "2027-03-10T23:59:00",
              "groupChangeDeadline": "2027-03-10T23:59:00"
            }
            """;

    static final String UPDATE_RESPONSE = """
            {
              "id": 1,
              "name": "Spring 2027",
              "status": "PLANNED",
              "startDate": "2027-02-01",
              "endDate": "2027-06-30",
              "registrationDeadline": "2027-02-20T23:59:00",
              "dropDeadline": "2027-03-10T23:59:00",
              "groupChangeDeadline": "2027-03-10T23:59:00"
            }
            """;

    static final String STATUS_REQUEST = "{\"status\":\"REGISTRATION\"}";

    static final String STATUS_RESPONSE = """
            {
              "id": 1,
              "name": "Spring 2027",
              "status": "REGISTRATION",
              "startDate": "2027-02-01",
              "endDate": "2027-06-30",
              "registrationDeadline": "2027-02-20T23:59:00",
              "dropDeadline": "2027-03-10T23:59:00",
              "groupChangeDeadline": "2027-03-10T23:59:00"
            }
            """;

    static final String LIST_RESPONSE = """
            [
              {
                "id": 1,
                "name": "Spring 2027",
                "status": "PLANNED",
                "startDate": "2027-02-01",
                "endDate": "2027-06-30",
                "registrationDeadline": "2027-02-20T23:59:00",
                "dropDeadline": "2027-03-10T23:59:00",
                "groupChangeDeadline": "2027-03-10T23:59:00"
              }
            ]
            """;

    static final String CURRENT_RESPONSE = """
            {
              "id": 1,
              "name": "Spring 2027",
              "status": "PLANNED",
              "startDate": "2027-02-01",
              "endDate": "2027-06-30",
              "registrationDeadline": "2027-02-20T23:59:00",
              "dropDeadline": "2027-03-10T23:59:00",
              "groupChangeDeadline": "2027-03-10T23:59:00"
            }
            """;

    static final String GET_RESPONSE = """
            {
              "id": 1,
              "name": "Spring 2027",
              "status": "PLANNED",
              "startDate": "2027-02-01",
              "endDate": "2027-06-30",
              "registrationDeadline": "2027-02-20T23:59:00",
              "dropDeadline": "2027-03-10T23:59:00",
              "groupChangeDeadline": "2027-03-10T23:59:00"
            }
            """;

    static final String CREATE_WINDOW_REQUEST = "{\"termId\":1,\"level\":1,\"opensAt\":\"2027-02-01T08:00:00\",\"closesAt\":\"2027-02-20T23:59:00\"}";

    static final String CREATE_WINDOW_RESPONSE = "{\"id\":1,\"termId\":1,\"level\":1,\"opensAt\":\"2027-02-01T08:00:00\",\"closesAt\":\"2027-02-20T23:59:00\"}";

    static final String WINDOWS_RESPONSE = "[{\"id\":1,\"termId\":1,\"level\":1,\"opensAt\":\"2027-02-01T08:00:00\",\"closesAt\":\"2027-02-20T23:59:00\"}]";
}
