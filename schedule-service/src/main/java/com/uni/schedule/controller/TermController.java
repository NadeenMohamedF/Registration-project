package com.uni.schedule.controller;

import com.uni.schedule.common.ApiError;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;

import com.uni.schedule.dto.Dtos.*;
import com.uni.schedule.service.TermService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.uni.schedule.controller.ApiExamples.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Terms")
public class TermController {
    private final TermService service;

    public TermController(TermService service) { this.service = service; }

    @Operation(summary = "Admin: create a term with registration, drop and group-change deadlines")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = CREATE_REQUEST)))
    @ApiResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TermResponse.class),
                    examples = @ExampleObject(value = CREATE_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Invalid dates", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/terms")
    @ResponseStatus(HttpStatus.CREATED)
    public TermResponse create(@Valid @RequestBody TermRequest r) { return service.create(r); }

    @Operation(summary = "Admin: update a term")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = UPDATE_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TermResponse.class),
                    examples = @ExampleObject(value = UPDATE_RESPONSE)))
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
    @PutMapping("/terms/{id}")
    public TermResponse update(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody TermRequest r) { return service.update(id, r); }

    @Operation(summary = "Admin: move a term to its next status",
            description = "PLANNED -> REGISTRATION -> RUNNING -> EXAMS -> CLOSED, one step at a time (409 otherwise).")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = STATUS_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TermResponse.class),
                    examples = @ExampleObject(value = STATUS_RESPONSE)))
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
    @PatchMapping("/terms/{id}/status")
    public TermResponse status(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody StatusRequest r) { return service.changeStatus(id, r.status()); }

    @Operation(summary = "List terms")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = TermResponse.class)),
                    examples = @ExampleObject(value = LIST_RESPONSE)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/terms")
    public List<TermResponse> list() { return service.list(); }

    @Operation(summary = "The current term (registration, running or exams)")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TermResponse.class),
                    examples = @ExampleObject(value = CURRENT_RESPONSE)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "404", description = "No active term", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/terms/current")
    public TermResponse current() { return service.current(); }

    @Operation(summary = "Get a term")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TermResponse.class),
                    examples = @ExampleObject(value = GET_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/terms/{id}")
    public TermResponse get(@Parameter(example = "1") @PathVariable Long id) { return service.get(id); }

    @Operation(summary = "Admin: open a registration window for a student level")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = CREATE_WINDOW_REQUEST)))
    @ApiResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = WindowResponse.class),
                    examples = @ExampleObject(value = CREATE_WINDOW_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "409", description = "Window for that level already exists", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/registration-windows")
    @ResponseStatus(HttpStatus.CREATED)
    public WindowResponse createWindow(@Valid @RequestBody WindowRequest r) { return service.createWindow(r); }

    @Operation(summary = "Registration windows of a term")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = WindowResponse.class)),
                    examples = @ExampleObject(value = WINDOWS_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/registration-windows")
    public List<WindowResponse> windows(@Parameter(example = "1") @RequestParam Long termId) { return service.listWindows(termId); }

    @Operation(summary = "Admin: delete a registration window")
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
    @DeleteMapping("/registration-windows/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWindow(@Parameter(example = "1") @PathVariable Long id) { service.deleteWindow(id); }
}
