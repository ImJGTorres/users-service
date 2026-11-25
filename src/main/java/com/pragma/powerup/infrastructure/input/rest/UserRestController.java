package com.pragma.powerup.infrastructure.input.rest;

import com.pragma.powerup.application.dto.request.AccountRequestDto;
import com.pragma.powerup.application.dto.request.UserRequestDto;
import com.pragma.powerup.application.dto.response.UserPhoneResponseDto;
import com.pragma.powerup.application.dto.response.UserResponseDto;
import com.pragma.powerup.application.dto.response.UserRoleResponseDto;
import com.pragma.powerup.application.handler.IUserHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserRestController {

    private final IUserHandler userHandler;

    @Operation(summary = "Create an owner account")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Owner created",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid data or underage user", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email or identity document already registered",
                    content = @Content)
    })
    @PostMapping("/owners")
    public ResponseEntity<UserResponseDto> saveOwner(@Valid @RequestBody UserRequestDto userRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userHandler.saveOwner(userRequestDto));
    }

    @Operation(summary = "Create an employee account")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Employee created",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid data", content = @Content),
            @ApiResponse(responseCode = "401", description = "Missing or invalid token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Only an owner can create employees", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email or identity document already registered",
                    content = @Content)
    })
    @PostMapping("/employees")
    public ResponseEntity<UserResponseDto> saveEmployee(@Valid @RequestBody AccountRequestDto accountRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userHandler.saveEmployee(accountRequestDto));
    }

    @Operation(summary = "Register a client account (public, no token needed)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Client created",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid data", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email or identity document already registered",
                    content = @Content)
    })
    @PostMapping("/clients")
    public ResponseEntity<UserResponseDto> saveClient(@Valid @RequestBody AccountRequestDto accountRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userHandler.saveClient(accountRequestDto));
    }

    @Operation(summary = "Get the id and role of a user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User found",
            content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = UserRoleResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "User not found",
                    content = @Content)
    })
    @GetMapping(value = "/users/{id}", produces = "application/json")
    public ResponseEntity<UserRoleResponseDto> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userHandler.getUserById(id));
    }

    @Operation(summary = "Get the phone of a client (only for employees, to notify the client)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Phone of the client",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserPhoneResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Only an employee can read a client phone",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "The user does not exist or is not a client",
                    content = @Content)
    })
    @GetMapping(value = "/clients/{id}/phone", produces = "application/json")
    public ResponseEntity<UserPhoneResponseDto> getClientPhone(@PathVariable Long id) {
        return ResponseEntity.ok(userHandler.getClientPhone(id));
    }
}
