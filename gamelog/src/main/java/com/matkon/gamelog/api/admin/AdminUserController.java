package com.matkon.gamelog.api.admin;

import com.matkon.gamelog.domain.user.ports.in.CreateUserUseCase;
import com.matkon.gamelog.domain.user.ports.in.DeleteUserUseCase;
import com.matkon.gamelog.domain.user.ports.in.ListUsersUseCase;
import com.matkon.gamelog.domain.user.ports.in.SetUserPasswordUseCase;
import com.matkon.gamelog.domain.user.ports.in.UpdateUserAccessUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final ListUsersUseCase listUsersUseCase;
    private final CreateUserUseCase createUserUseCase;
    private final UpdateUserAccessUseCase updateUserAccessUseCase;
    private final SetUserPasswordUseCase setUserPasswordUseCase;
    private final DeleteUserUseCase deleteUserUseCase;

    @GetMapping
    @Operation(summary = "Get every user with the size of their library")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<List<AdminUserResponse>> getUsers() {
        return ResponseEntity.ok(listUsersUseCase.listUsers().stream()
                .map(user -> new AdminUserResponse(user.id(), user.username(), user.role(), user.enabled(),
                        user.createdAt(), user.lastLoginAt(), user.games(), user.movies(), user.tvShows()))
                .toList());
    }

    @PostMapping
    @Operation(summary = "Create a user account")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User created"),
            @ApiResponse(responseCode = "409", description = "Conflict - Username already taken.")
    })
    public ResponseEntity<Void> createUser(@Valid @RequestBody CreateUserRequest request) {
        createUserUseCase.createUser(request.username(), request.password(), request.role());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Set the role of a user and block or unblock them, ends their sessions on a change")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Access updated"),
            @ApiResponse(responseCode = "400", description = "Bad request - You cannot change your own access."),
            @ApiResponse(responseCode = "404", description = "Not found - User was not found.")
    })
    public ResponseEntity<Void> updateAccess(@PathVariable Long id, @Valid @RequestBody UserAccessRequest request,
                                             Authentication authentication) {
        updateUserAccessUseCase.updateAccess(id, request.role(), request.enabled(), authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/password")
    @Operation(summary = "Set a new password for a user and end their sessions")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Password set"),
            @ApiResponse(responseCode = "400", description = "Bad request - You cannot reset your own password here."),
            @ApiResponse(responseCode = "404", description = "Not found - User was not found.")
    })
    public ResponseEntity<Void> setPassword(@PathVariable Long id, @Valid @RequestBody UserPasswordRequest request,
                                            Authentication authentication) {
        setUserPasswordUseCase.setPassword(id, request.password(), authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a user with their whole library")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User deleted"),
            @ApiResponse(responseCode = "400", description = "Bad request - You cannot delete your own account."),
            @ApiResponse(responseCode = "404", description = "Not found - User was not found.")
    })
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Authentication authentication) {
        deleteUserUseCase.deleteUser(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
