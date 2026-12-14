package com.uni.grade.controller;

final class ApiExamples {
    private ApiExamples() {}

    static final String ERROR_400 = "{\"status\":400,\"message\":\"Validation failed\",\"errors\":{}}";

    static final String ERROR_401 = "{\"status\":401,\"message\":\"Authentication required or token invalid\",\"errors\":{}}";

    static final String ERROR_403 = "{\"status\":403,\"message\":\"Access denied\",\"errors\":{}}";

    static final String ERROR_404 = "{\"status\":404,\"message\":\"Resource not found\",\"errors\":{}}";

    static final String ERROR_409 = "{\"status\":409,\"message\":\"Operation conflicts with current state\",\"errors\":{}}";

    static final String ERROR_503 = "{\"status\":503,\"message\":\"A required service is temporarily unavailable\",\"errors\":{}}";

    static final String ENTER_REQUEST = "{\"studentId\":1,\"courseId\":1,\"termId\":1,\"score\":84}";

    static final String ENTER_RESPONSE = """
            {
              "id": 1,
              "studentId": 1,
              "courseId": 1,
              "courseCode": "CS101",
              "termId": 1,
              "credits": 3,
              "score": 84,
              "letter": "B",
              "points": 3,
              "passed": true,
              "attemptNo": 1,
              "repeated": false
            }
            """;

    static final String BULK_REQUEST = "{\"termId\":1,\"entries\":[{\"studentId\":1,\"courseId\":1,\"score\":84}]}";

    static final String BULK_RESPONSE = """
            [
              {
                "id": 1,
                "studentId": 1,
                "courseId": 1,
                "courseCode": "CS101",
                "termId": 1,
                "credits": 3,
                "score": 84,
                "letter": "B",
                "points": 3,
                "passed": true,
                "attemptNo": 1,
                "repeated": false
              }
            ]
            """;

    static final String PUBLISH_RESPONSE = "{\"termId\":1,\"studentsUpdated\":1,\"gradesPublished\":1}";

    static final String CORRECT_REQUEST = "{\"score\":84,\"reason\":\"Verified against the original exam script\"}";

    static final String CORRECT_RESPONSE = """
            {
              "id": 1,
              "studentId": 1,
              "courseId": 1,
              "courseCode": "CS101",
              "termId": 1,
              "credits": 3,
              "score": 84,
              "letter": "B",
              "points": 3,
              "passed": true,
              "attemptNo": 1,
              "repeated": false
            }
            """;

    static final String TRANSCRIPT_RESPONSE = """
            {
              "studentId": 1,
              "cumulativeGpa": 3,
              "earnedHours": 3,
              "terms": [
                {
                  "termId": 1,
                  "published": true,
                  "termGpa": 3,
                  "termHours": 3,
                  "grades": [
                    {
                      "id": 1,
                      "studentId": 1,
                      "courseId": 1,
                      "courseCode": "CS101",
                      "termId": 1,
                      "credits": 3,
                      "score": 84,
                      "letter": "B",
                      "points": 3,
                      "passed": true,
                      "attemptNo": 1,
                      "repeated": false
                    }
                  ]
                }
              ]
            }
            """;

    static final String SUMMARY_RESPONSE = "{\"studentId\":1,\"passedCourseIds\":[1],\"failedCourseIds\":[]}";

    static final String DEGREE_RESPONSE = """
            {
              "studentId": 1,
              "majorId": 1,
              "earnedHours": 3,
              "requiredHours": 1,
              "percent": 25,
              "levels": [
                {
                  "level": 1,
                  "requiredCredits": 1,
                  "earnedCredits": 1
                }
              ],
              "categories": [
                {
                  "category": "FACULTY",
                  "requiredCredits": 1,
                  "earnedCredits": 1
                }
              ],
              "items": [
                {
                  "courseId": 1,
                  "courseCode": "CS101",
                  "courseName": "Programming I",
                  "credits": 3,
                  "level": 1,
                  "category": "FACULTY",
                  "compulsory": true,
                  "status": "PASSED"
                }
              ]
            }
            """;

    static final String GRADUATION_RESPONSE = "{\"studentId\":1,\"eligible\":false,\"gpa\":3.4,\"missing\":[\"Compulsory course not passed: CS102\"]}";
}
