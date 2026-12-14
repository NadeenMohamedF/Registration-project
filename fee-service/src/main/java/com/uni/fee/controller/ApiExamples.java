package com.uni.fee.controller;


final class ApiExamples {
    private ApiExamples() {}

    static final String ERROR_400 = "{\"status\":400,\"message\":\"Validation failed\",\"errors\":{}}";

    static final String ERROR_401 = "{\"status\":401,\"message\":\"Authentication required or token invalid\",\"errors\":{}}";

    static final String ERROR_403 = "{\"status\":403,\"message\":\"Access denied\",\"errors\":{}}";

    static final String ERROR_404 = "{\"status\":404,\"message\":\"Resource not found\",\"errors\":{}}";

    static final String ERROR_409 = "{\"status\":409,\"message\":\"Operation conflicts with current state\",\"errors\":{}}";

    static final String ERROR_503 = "{\"status\":503,\"message\":\"A required service is temporarily unavailable\",\"errors\":{}}";

    static final String CREATE_REQUEST = "{\"studySystem\":\"MAINSTREAM\",\"admissionYear\":2027,\"unitRate\":170,\"studyExpenses\":500,\"bookFee\":100}";

    static final String CREATE_RESPONSE = """
            {
              "id": 1,
              "studySystem": "MAINSTREAM",
              "unitType": "PER_COURSE",
              "admissionYear": 2025,
              "unitRate": 150,
              "studyExpenses": 500,
              "bookFee": 100
            }
            """;

    static final String UPDATE_REQUEST = "{\"studySystem\":\"MAINSTREAM\",\"admissionYear\":2027,\"unitRate\":170,\"studyExpenses\":500,\"bookFee\":100}";

    static final String UPDATE_RESPONSE = """
            {
              "id": 1,
              "studySystem": "MAINSTREAM",
              "unitType": "PER_COURSE",
              "admissionYear": 2025,
              "unitRate": 150,
              "studyExpenses": 500,
              "bookFee": 100
            }
            """;

    static final String POLICIES_RESPONSE = """
            [
              {
                "id": 1,
                "studySystem": "MAINSTREAM",
                "unitType": "PER_COURSE",
                "admissionYear": 2025,
                "unitRate": 150,
                "studyExpenses": 500,
                "bookFee": 100
              }
            ]
            """;

    static final String SYNC_REQUEST = """
            {
              "studentId": 1,
              "termId": 1,
              "studySystem": "MAINSTREAM",
              "admissionYear": 2025,
              "courses": [
                {
                  "courseId": 1,
                  "courseCode": "CS101",
                  "credits": 3
                }
              ]
            }
            """;

    static final String SYNC_RESPONSE = """
            {
              "id": 1,
              "studentId": 1,
              "termId": 1,
              "unitType": "PER_COURSE",
              "tuition": 150,
              "studyExpenses": 500,
              "bookFee": 100,
              "total": 750,
              "paid": 750,
              "outstanding": 0,
              "status": "PAID",
              "lines": [
                {
                  "courseId": 1,
                  "courseCode": "CS101",
                  "units": 1,
                  "unitRate": 150,
                  "amount": 750
                }
              ]
            }
            """;

    static final String INVOICES_RESPONSE = """
            [
              {
                "id": 1,
                "studentId": 1,
                "termId": 1,
                "unitType": "PER_COURSE",
                "tuition": 150,
                "studyExpenses": 500,
                "bookFee": 100,
                "total": 750,
                "paid": 750,
                "outstanding": 0,
                "status": "PAID",
                "lines": [
                  {
                    "courseId": 1,
                    "courseCode": "CS101",
                    "units": 1,
                    "unitRate": 150,
                    "amount": 750
                  }
                ]
              }
            ]
            """;

    static final String BALANCE_RESPONSE = "{\"studentId\":1,\"totalOutstanding\":0,\"credit\":0}";

    static final String REGISTRATION_STATUS_RESPONSE = "{\"studentId\":1,\"previousUnpaid\":0,\"policyExists\":true}";

    static final String PAID_STATUS_REQUEST = "{\"termId\":1,\"studentIds\":[1]}";

    static final String PAID_STATUS_RESPONSE = "{\"termId\":1,\"paid\":{\"1\":true}}";

    static final String PAY_REQUEST = "{\"amount\":750}";

    static final String PAY_RESPONSE = "{\"id\":1,\"amount\":750,\"allocation\":\"invoice 1: 750.00;\",\"paidAt\":\"2027-02-03T10:15:00\"}";

    static final String PAYMENTS_RESPONSE = "[{\"id\":1,\"amount\":750,\"allocation\":\"invoice 1: 750.00;\",\"paidAt\":\"2027-02-03T10:15:00\"}]";
}
