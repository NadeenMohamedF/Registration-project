package com.uni.branching.controller;

final class ApiExamples {
    private ApiExamples() {}

    static final String ERROR_400 = "{\"status\":400,\"message\":\"Validation failed\",\"errors\":{}}";

    static final String ERROR_401 = "{\"status\":401,\"message\":\"Authentication required or token invalid\",\"errors\":{}}";

    static final String ERROR_403 = "{\"status\":403,\"message\":\"Access denied\",\"errors\":{}}";

    static final String ERROR_404 = "{\"status\":404,\"message\":\"Resource not found\",\"errors\":{}}";

    static final String ERROR_409 = "{\"status\":409,\"message\":\"Operation conflicts with current state\",\"errors\":{}}";

    static final String ERROR_503 = "{\"status\":503,\"message\":\"A required service is temporarily unavailable\",\"errors\":{}}";

    static final String CREATE_REQUEST = "{\"name\":\"Year 3 major selection\",\"majors\":[{\"majorId\":1,\"minGpa\":2.5,\"capacity\":30}]}";

    static final String CREATE_RESPONSE = """
            {
              "id": 1,
              "name": "Year 3 major selection",
              "status": "OPEN",
              "createdAt": "2027-02-03T10:15:00",
              "majors": [
                {
                  "majorId": 1,
                  "majorName": "Computer Science",
                  "minGpa": 2.5,
                  "capacity": 30
                }
              ]
            }
            """;

    static final String LIST_RESPONSE = """
            [
              {
                "id": 1,
                "name": "Year 3 major selection",
                "status": "OPEN",
                "createdAt": "2027-02-03T10:15:00",
                "majors": [
                  {
                    "majorId": 1,
                    "majorName": "Computer Science",
                    "minGpa": 2.5,
                    "capacity": 30
                  }
                ]
              }
            ]
            """;

    static final String OPEN_RESPONSE = """
            {
              "id": 1,
              "name": "Year 3 major selection",
              "status": "OPEN",
              "createdAt": "2027-02-03T10:15:00",
              "majors": [
                {
                  "majorId": 1,
                  "majorName": "Computer Science",
                  "minGpa": 2.5,
                  "capacity": 30
                }
              ]
            }
            """;

    static final String GET_RESPONSE = """
            {
              "id": 1,
              "name": "Year 3 major selection",
              "status": "OPEN",
              "createdAt": "2027-02-03T10:15:00",
              "majors": [
                {
                  "majorId": 1,
                  "majorName": "Computer Science",
                  "minGpa": 2.5,
                  "capacity": 30
                }
              ]
            }
            """;

    static final String SUBMIT_REQUEST = "{\"majorIds\":[1]}";

    static final String SUBMIT_RESPONSE = """
            {
              "roundId": 1,
              "studentId": 1,
              "gpa": 3.4,
              "earnedHours": 3,
              "majorIds": [
                1
              ],
              "submittedAt": "2027-02-03T10:15:00"
            }
            """;

    static final String MY_PREFERENCE_RESPONSE = """
            {
              "roundId": 1,
              "studentId": 1,
              "gpa": 3.4,
              "earnedHours": 3,
              "majorIds": [
                1
              ],
              "submittedAt": "2027-02-03T10:15:00"
            }
            """;

    static final String CLOSE_RESPONSE = """
            {
              "id": 1,
              "name": "Year 3 major selection",
              "status": "CLOSED",
              "createdAt": "2027-02-03T10:15:00",
              "majors": [
                {
                  "majorId": 1,
                  "majorName": "Computer Science",
                  "minGpa": 2.5,
                  "capacity": 30
                }
              ]
            }
            """;

    static final String PREVIEW_RESPONSE = """
            {
              "roundId": 1,
              "status": "CLOSED",
              "rows": [
                {
                  "studentId": 1,
                  "studentName": "Sam Student",
                  "gpa": 3.4,
                  "earnedHours": 3,
                  "majorId": 1,
                  "status": "ALLOCATED",
                  "manual": false
                }
              ],
              "unassigned": 0
            }
            """;

    static final String RESOLVE_REQUEST = "{\"majorId\":1}";

    static final String RESOLVE_RESPONSE = """
            {
              "roundId": 1,
              "status": "CLOSED",
              "rows": [
                {
                  "studentId": 1,
                  "studentName": "Sam Student",
                  "gpa": 3.4,
                  "earnedHours": 3,
                  "majorId": 1,
                  "status": "ALLOCATED",
                  "manual": false
                }
              ],
              "unassigned": 0
            }
            """;

    static final String PUBLISH_RESPONSE = "{\"roundId\":1,\"assigned\":1}";

    static final String RESULT_RESPONSE = "{\"roundId\":1,\"majorId\":1,\"majorName\":\"Computer Science\",\"status\":\"ALLOCATED\"}";
}
