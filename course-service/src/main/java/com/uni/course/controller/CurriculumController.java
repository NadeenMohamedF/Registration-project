package com.uni.course.controller;

import com.uni.course.common.ApiError;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;

import com.uni.course.dto.Dtos.*;
import com.uni.course.service.CurriculumService;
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
@Tag(name = "Curriculum")
public class CurriculumController {
    private final CurriculumService service;

    public CurriculumController(CurriculumService service) { this.service = service; }

    @Operation(summary = "Curriculum for a major",
            description = "Shared items plus the items of ?majorId. Without majorId only shared items. allMajors=true returns everything (admin/internal).")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = CurriculumItemResponse.class)),
                    examples = @ExampleObject(value = CURRICULUM_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @ApiResponse(responseCode = "403", description = "Only admins and internal services can list all majors",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class),
                    examples = @ExampleObject(value = ERROR_403)))
    @PreAuthorize("!#allMajors or hasAnyRole('ADMIN','SERVICE')")
    @GetMapping("/curriculum")
    public List<CurriculumItemResponse> curriculum(@Parameter(example = "1") @RequestParam(required = false) Long majorId,
                                                   @RequestParam(defaultValue = "false") boolean allMajors) {
        return service.curriculum(majorId, allMajors);
    }

    @Operation(summary = "Is a course in the curriculum of a major?", description = "Used by registration-service.")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CurriculumCheck.class),
                    examples = @ExampleObject(value = CHECK_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/curriculum/check")
    public CurriculumCheck check(@Parameter(example = "1") @RequestParam Long courseId, @Parameter(example = "1") @RequestParam(required = false) Long majorId) {
        return service.check(courseId, majorId);
    }

    @Operation(summary = "Admin: add a course to the curriculum")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = ADD_REQUEST)))
    @ApiResponse(responseCode = "201", description = "Added",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CurriculumItemResponse.class),
                    examples = @ExampleObject(value = ADD_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "409", description = "Already in curriculum", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/curriculum-items")
    @ResponseStatus(HttpStatus.CREATED)
    public CurriculumItemResponse add(@Valid @RequestBody CurriculumItemRequest r) { return service.addItem(r); }

    @Operation(summary = "Admin: remove a curriculum item")
    @ApiResponse(responseCode = "204", description = "No Content", content = @Content)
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
    @DeleteMapping("/curriculum-items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@Parameter(example = "1") @PathVariable Long id) { service.removeItem(id); }

}
