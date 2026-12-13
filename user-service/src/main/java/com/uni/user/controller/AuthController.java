package com.uni.user.controller;

import com.uni.user.common.ApiError;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import com.uni.user.dto.Dtos.*;
import com.uni.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import static com.uni.user.controller.ApiExamples.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {
    private final UserService service;

    public AuthController(UserService service) { this.service = service; }

    @Operation(summary = "Student self-registration",
            description = "CREDIT students must send majorId; MAINSTREAM students must not.")
    @SecurityRequirements
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = REGISTER_REQUEST)))
    @ApiResponse(responseCode = "201", description = "Account created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class),
                    examples = @ExampleObject(value = REGISTER_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "409", description = "Email or student code already used", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_409)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest r) { return service.register(r); }

    @Operation(summary = "Login", description = "Returns a JWT with the userId, role and name claims.")
    @SecurityRequirements
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json", examples = @ExampleObject(value = LOGIN_REQUEST)))
    @ApiResponse(responseCode = "200", description = "Token issued",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = LoginResponse.class),
                    examples = @ExampleObject(value = LOGIN_RESPONSE)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_400)))
    @ApiResponse(responseCode = "401", description = "Wrong email or password", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_401)))
    @ApiResponse(responseCode = "403", description = "Account deactivated", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_403)))
    @ApiResponse(responseCode = "503", description = "The service or a required dependency is unavailable", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = ERROR_503)))
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest r) { return service.login(r); }
}
