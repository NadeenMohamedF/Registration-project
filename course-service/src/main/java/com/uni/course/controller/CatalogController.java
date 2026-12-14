package com.uni.course.controller;

import com.uni.course.common.ApiError;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import com.uni.course.dto.Dtos.*;
import com.uni.course.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.uni.course.controller.ApiExamples.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Catalog")
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) { this.service = service; }

    @Operation(summary = "List study systems (MAINSTREAM level 3, CREDIT level 1)")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = StudySystemResponse.class)),
                    examples = @ExampleObject(value = SYSTEMS_RESPONSE)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/study-systems")
    public List<StudySystemResponse> systems() { return service.listSystems(); }

    @Operation(summary = "Admin: change the specialization level of a study system")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = UPDATE_SYSTEM_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = StudySystemResponse.class),
                    examples = @ExampleObject(value = UPDATE_SYSTEM_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/study-systems/{id}")
    public StudySystemResponse updateSystem(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody StudySystemRequest r) {
        return service.updateSystem(id, r);
    }

    @Operation(summary = "List majors (public, used by the registration form)")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = MajorResponse.class)),
                    examples = @ExampleObject(value = MAJORS_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/majors")
    public List<MajorResponse> majors(@RequestParam(defaultValue = "true") boolean onlyActive) { return service.listMajors(onlyActive); }

    @Operation(summary = "Get a major (public)")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = MajorResponse.class),
                    examples = @ExampleObject(value = MAJOR_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "404", description = "Not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/majors/{id}")
    public MajorResponse major(@Parameter(example = "1") @PathVariable Long id) { return service.getMajor(id); }

    @Operation(summary = "Admin: create a major")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = CREATE_MAJOR_REQUEST)))
    @ApiResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = MajorResponse.class),
                    examples = @ExampleObject(value = CREATE_MAJOR_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "409", description = "Code already exists", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/majors")
    @ResponseStatus(HttpStatus.CREATED)
    public MajorResponse createMajor(@Valid @RequestBody MajorRequest r) { return service.createMajor(r); }

    @Operation(summary = "Admin: update a major")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = UPDATE_MAJOR_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = MajorResponse.class),
                    examples = @ExampleObject(value = UPDATE_MAJOR_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "409", description = "The operation is blocked by a business rule or conflicting state", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/majors/{id}")
    public MajorResponse updateMajor(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody MajorRequest r) { return service.updateMajor(id, r); }

    @Operation(summary = "Admin: deactivate a major", description = "409 if curriculum items still use it.")
    @ApiResponse(responseCode = "204", description = "No Content", content = @Content)
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "409", description = "The operation is blocked by a business rule or conflicting state", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/majors/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMajor(@Parameter(example = "1") @PathVariable Long id) { service.deactivateMajor(id); }

    @Operation(summary = "List courses")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = CourseResponse.class)),
                    examples = @ExampleObject(value = COURSES_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/courses")
    public List<CourseResponse> courses(@RequestParam(defaultValue = "true") boolean onlyActive) { return service.listCourses(onlyActive); }

    @Operation(summary = "Get a course")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CourseResponse.class),
                    examples = @ExampleObject(value = COURSE_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "404", description = "Not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/courses/{id}")
    public CourseResponse course(@Parameter(example = "1") @PathVariable Long id) { return service.getCourse(id); }

    @Operation(summary = "Admin: create a course (0-6 credits)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = CREATE_COURSE_REQUEST)))
    @ApiResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CourseResponse.class),
                    examples = @ExampleObject(value = CREATE_COURSE_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Credits out of range or missing fields", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse createCourse(@Valid @RequestBody CourseRequest r) { return service.createCourse(r); }

    @Operation(summary = "Admin: update a course")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = UPDATE_COURSE_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CourseResponse.class),
                    examples = @ExampleObject(value = UPDATE_COURSE_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "409", description = "The operation is blocked by a business rule or conflicting state", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/courses/{id}")
    public CourseResponse updateCourse(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody CourseRequest r) { return service.updateCourse(id, r); }

    @Operation(summary = "Admin: deactivate a course", description = "409 if it is a prerequisite of an active course.")
    @ApiResponse(responseCode = "204", description = "No Content", content = @Content)
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "409", description = "The operation is blocked by a business rule or conflicting state", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@Parameter(example = "1") @PathVariable Long id) { service.deactivateCourse(id); }

    @Operation(summary = "Prerequisite course ids of a course")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Long.class)),
                    examples = @ExampleObject(value = PREREQUISITES_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/courses/{id}/prerequisites")
    public List<Long> prerequisites(@Parameter(example = "1") @PathVariable Long id) { return service.prerequisitesOf(id); }

    @Operation(summary = "Admin: replace the prerequisites of a course", description = "409 when the change would create a cycle.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = SET_PREREQUISITES_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Long.class)),
                    examples = @ExampleObject(value = SET_PREREQUISITES_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "409", description = "The operation is blocked by a business rule or conflicting state", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/courses/{id}/prerequisites")
    public List<Long> setPrerequisites(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody PrerequisitesRequest r) {
        return service.setPrerequisites(id, r.prerequisiteIds());
    }

    @Operation(summary = "All prerequisite edges")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = PrerequisiteEdge.class)),
                    examples = @ExampleObject(value = EDGES_RESPONSE)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/prerequisites")
    public List<PrerequisiteEdge> edges() { return service.allEdges(); }
}
