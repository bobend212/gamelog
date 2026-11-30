package com.matkon.gamelog.api.auth;

import com.matkon.gamelog.domain.user.model.User;
import com.matkon.gamelog.domain.user.ports.in.ChangeOwnPasswordUseCase;
import com.matkon.gamelog.domain.user.ports.in.GetUserUseCase;
import com.matkon.gamelog.domain.user.ports.in.RecordLoginUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final GetUserUseCase getUserUseCase;
    private final RecordLoginUseCase recordLoginUseCase;
    private final ChangeOwnPasswordUseCase changeOwnPasswordUseCase;
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    @PutMapping("/password")
    @Operation(summary = "Change your own password, logs out your other sessions")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Password changed"),
            @ApiResponse(responseCode = "400", description = "Bad request - Your current password is wrong.")
    })
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest changePasswordRequest,
                                               HttpServletRequest request, Authentication authentication) {
        changeOwnPasswordUseCase.changeOwnPassword(authentication.getName(), changePasswordRequest.currentPassword(),
                changePasswordRequest.newPassword(), request.getSession().getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    @Operation(summary = "Log in with username and password and start a session")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Logged in"),
            @ApiResponse(responseCode = "401", description = "Invalid username or password")
    })
    public ResponseEntity<CurrentUserResponse> login(@Valid @RequestBody LoginRequest loginRequest,
                                                     HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(loginRequest.username(), loginRequest.password()));
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        recordLoginUseCase.recordLogin(authentication.getName());
        return ResponseEntity.ok(toResponse(getUserUseCase.getUser(authentication.getName())));
    }

    @PostMapping("/logout")
    @Operation(summary = "Log out and end the session")
    @ApiResponse(responseCode = "204", description = "Logged out")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        logoutHandler.logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get the logged in user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved"),
            @ApiResponse(responseCode = "401", description = "Not logged in")
    })
    public ResponseEntity<CurrentUserResponse> me(Authentication authentication) {
        return ResponseEntity.ok(toResponse(getUserUseCase.getUser(authentication.getName())));
    }

    private static CurrentUserResponse toResponse(User user) {
        return new CurrentUserResponse(user.id(), user.username(), user.role());
    }
}
