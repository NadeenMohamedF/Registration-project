package com.uni.user.controller;

import com.uni.user.common.ApiError;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;

import com.uni.user.dto.Dtos.*;
import com.uni.user.model.Role;
import com.uni.user.security.Access;
import com.uni.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static com.uni.user.controller.ApiExamples.*;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    @Operation(summary = "My profile")
    @ApiResponse(responseCode = "200", description = "Profile",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class),
                    examples = @ExampleObject(value = ME_RESPONSE)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @GetMapping("/me")
    public UserResponse me() { return service.get(Access.current().userId()); }

    @Operation(summary = "Update my phone and address", description = "Students may change phone and address only.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = UPDATE_ME_REQUEST)))
    @ApiResponse(responseCode = "200", description = "Updated",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class),
                    examples = @ExampleObject(value = UPDATE_ME_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PutMapping("/me")
    public UserResponse updateMe(@Valid @RequestBody UpdateProfileRequest r) {
        return service.updateProfile(Access.current().userId(), r);
    }

    @Operation(summary = "Admin: create a user (student or admin)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = CREATE_REQUEST)))
    @ApiResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class),
                    examples = @ExampleObject(value = CREATE_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "409", description = "Duplicate email/student code", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody AdminCreateUserRequest r) { return service.adminCreate(r); }

    @Operation(summary = "Admin: list users", description = "Optional filter ?role=STUDENT|ADMIN")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = UserResponse.class)),
                    examples = @ExampleObject(value = LIST_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<UserResponse> list(@RequestParam(required = false) Role role) { return service.list(role); }

    @Operation(summary = "Get a user (self or admin)")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class),
                    examples = @ExampleObject(value = GET_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("@access.selfOrStaff(#id)")
    @GetMapping("/{id}")
    public UserResponse get(@Parameter(example = "1") @PathVariable Long id) { return service.get(id); }

    @Operation(summary = "Admin: activate or deactivate an account")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = ACTIVE_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class),
                    examples = @ExampleObject(value = ACTIVE_RESPONSE)))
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
    @PatchMapping("/{id}/active")
    public UserResponse active(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody ActiveRequest r) {
        return service.setActive(id, r.active());
    }

    @Operation(summary = "Admin: change a student's major (audited)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = MAJOR_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class),
                    examples = @ExampleObject(value = MAJOR_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Unknown major or not a student", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "The caller lacks permission for this operation", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE')")
    @PatchMapping("/{id}/major")
    public UserResponse major(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody MajorRequest r) {
        return service.changeMajor(id, r.majorId(), Access.current().userId());
    }

    @Operation(summary = "Internal: apply all major assignments for one round atomically")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = PUBLISH_REQUEST)))
    @ApiResponse(responseCode = "204", description = "No Content", content = @Content)
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "This operation requires an internal service identity", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "Requested record was not found", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('SERVICE')")
    @PutMapping("/major-publications/{roundId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void publish(@Parameter(example = "1") @PathVariable Long roundId, @Valid @RequestBody List<@Valid Assignment> assignments) {
        service.publishMajors(roundId, assignments, Access.current().userId());
    }

    @Operation(summary = "Internal: apply the full academic standing batch for grade publication",
            description = "Updates all students in one transaction. Retrying the same batch ID is safe.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json",
            examples = @ExampleObject(value = STANDING_BATCH_REQUEST)))
    @ApiResponse(responseCode = "204", description = "Standing updated", content = @Content)
    @ApiResponse(responseCode = "400", description = "Malformed batch or a referenced account is not a student",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class),
                    examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "A valid bearer token is required",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class),
                    examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "An internal service identity is required",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class),
                    examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "404", description = "A student was not found",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class),
                    examples = @ExampleObject(value = ERROR_404)))
    @ApiResponse(responseCode = "503", description = "The service is unavailable",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class),
                    examples = @ExampleObject(value = ERROR_503)))
    @PreAuthorize("hasRole('SERVICE')")
    @PutMapping("/grade-publications/{batchId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void publishStanding(@Parameter(example = "780c77a3-e345-4812-8cfb-710457e9010e") @PathVariable UUID batchId,
                                @Valid @RequestBody StandingBatch batch) {
        service.applyStandingBatch(batchId, batch);
    }

    @Operation(summary = "Admin: major change history of a student")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = MajorAuditResponse.class)),
                    examples = @ExampleObject(value = MAJOR_AUDIT_RESPONSE)))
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
    @GetMapping("/{id}/major-audit")
    public List<MajorAuditResponse> majorAudit(@Parameter(example = "1") @PathVariable Long id) { return service.majorAudit(id); }

    @Operation(summary = "Academic info of a student",
            description = "Study system, batch, major, level, GPA, earned hours, warning. Self, admin or internal service.")
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AcademicInfo.class),
                    examples = @ExampleObject(value = ACADEMIC_INFO_RESPONSE)))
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
    @PreAuthorize("@access.selfOrStaff(#id)")
    @GetMapping("/{id}/academic-info")
    public AcademicInfo academicInfo(@Parameter(example = "1") @PathVariable Long id) { return service.academicInfo(id); }

    @Operation(summary = "Internal: update a student's standing (level, GPA, hours, warning)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = STANDING_REQUEST)))
    @ApiResponse(responseCode = "200", description = "OK",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AcademicInfo.class),
                    examples = @ExampleObject(value = STANDING_RESPONSE)))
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
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE')")
    @PutMapping("/{id}/academic-standing")
    public AcademicInfo standing(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody StandingRequest r) {
        return service.updateStanding(id, r);
    }
}
