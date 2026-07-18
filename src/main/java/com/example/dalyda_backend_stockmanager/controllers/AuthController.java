package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.UserDto;
import com.example.dalyda_backend_stockmanager.responses.GenericResponse;
import com.example.dalyda_backend_stockmanager.services.TokenRevocationService;
import com.example.dalyda_backend_stockmanager.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST controller for authentication — exposes login and logout endpoints. */
@Tag(name = "Authentication", description = "Login and logout endpoints.")
@RestController
@AllArgsConstructor
@Validated
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;
    private final TokenRevocationService tokenRevocationService;

    /** Authenticates a user with email and password and returns a signed JWT token */
    @SecurityRequirements
    @Operation(summary = "Login", description = "Authenticate with email and password. Returns a JWT token.")
    @PostMapping("/login")
    public ResponseEntity<GenericResponse<String>> login(@Valid @RequestBody UserDto.LoginDto loginDto) {
        // Authenticates the user's credentials and generates a JWT token if they are valid.
        var token = userService.logIn(loginDto);
        // Returns the generated JWT token to the client.
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("token to be used to login", token));
    }

    /** Logs Out and Revokes the JWT token of the logedIn person and clears their security context; the token cannot be reused after this call */
    @Operation(summary = "Logout", description = "Revokes the current JWT token and clears the security context. The token cannot be used again after this call.")
    @PostMapping("/logout")
    public ResponseEntity<GenericResponse<String>> logout(HttpServletRequest request,
                                                          HttpServletResponse response,
                                                          Authentication authentication) {
        if (authentication != null) {
            // get the value of the "Authorization" HTTP header from the incoming request.
            String authHeader = request.getHeader("Authorization");
            // check that the Authorization header exists and uses the Bearer token format.
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                // remove the "Bearer " prefix to extract only the JWT token.
                String token = authHeader.substring(7);

                // add the token to the revocation list so it can no longer be used for authentication.
                tokenRevocationService.revokeToken(token);
            }

            // clear the current user's authentication and invalidate the security context,effectively logging the user out of the application.
            new SecurityContextLogoutHandler().logout(request, response, authentication);
        }
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("User logged out successfully. Token has been revoked.", null));
    }
}
