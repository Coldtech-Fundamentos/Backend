package com.frigora.frigoraplatform.iam.interfaces.rest;

import com.frigora.frigoraplatform.iam.domain.services.UserCommandService;
import com.frigora.frigoraplatform.iam.interfaces.rest.resources.AuthenticatedUserResource;
import com.frigora.frigoraplatform.iam.interfaces.rest.resources.SignInResource;
import com.frigora.frigoraplatform.iam.interfaces.rest.resources.SignUpResource;
import com.frigora.frigoraplatform.iam.interfaces.rest.transform.AuthenticatedUserResourceFromEntityAssembler;
import com.frigora.frigoraplatform.iam.interfaces.rest.transform.SignInCommandFromResourceAssembler;
import com.frigora.frigoraplatform.iam.interfaces.rest.transform.SignUpCommandFromResourceAssembler;
import com.frigora.frigoraplatform.shared.interfaces.rest.resources.MessageResource;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AuthenticationController
 *
 * <p>This controller is responsible for handling authentication requests. It exposes two endpoints:
 *
 * <ul>
 *   <li>POST /api/v1/authentication/sign-in
 *   <li>POST /api/v1/authentication/sign-up
 * </ul>
 */
@RestController
@RequestMapping(value = "/api/v1/authentication", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Authentication", description = "Available Authentication Endpoints")
public class AuthenticationController {
    private final UserCommandService userCommandService;

    public AuthenticationController(UserCommandService userCommandService) {
        this.userCommandService = userCommandService;
    }

    /**
     * Handles the sign-in request.
     *
     * @param signInResource the sign-in request body.
     * @return the authenticated user resource.
     */
    @PostMapping("/sign-in")
    @Operation(summary = "Sign-in", description = "Sign-in with the provided credentials.")
    @SecurityRequirements
    @ApiResponses(
            value = {
                @ApiResponse(
                        responseCode = "200",
                        description = "User authenticated successfully."),
                @ApiResponse(responseCode = "404", description = "User not found.")
            })
    public ResponseEntity<AuthenticatedUserResource> signIn(
            @RequestBody SignInResource signInResource) {
        var signInCommand =
                SignInCommandFromResourceAssembler.toCommandFromResource(signInResource);
        var authenticatedUser = userCommandService.handle(signInCommand);
        if (authenticatedUser.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        var authenticatedUserResource =
                AuthenticatedUserResourceFromEntityAssembler.toResourceFromEntity(
                        authenticatedUser.get().getLeft(), authenticatedUser.get().getRight());
        return ResponseEntity.ok(authenticatedUserResource);
    }

    /**
     * Handles the sign-up request.
     *
     * @param signUpResource the sign-up request body.
     * @return the created user resource.
     */
    @PostMapping("/sign-up")
    @Operation(summary = "Sign-up", description = "Sign-up with the provided credentials.")
    @SecurityRequirements
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "User created successfully."),
                @ApiResponse(responseCode = "400", description = "Bad request.")
            })
    public ResponseEntity<?> signUp(@jakarta.validation.Valid @RequestBody SignUpResource signUpResource) {
        var signUpCommand =
                SignUpCommandFromResourceAssembler.toCommandFromResource(signUpResource);
        var user = userCommandService.handle(signUpCommand);
        if (user.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(new MessageResource("User created successfully"));
    }
}
