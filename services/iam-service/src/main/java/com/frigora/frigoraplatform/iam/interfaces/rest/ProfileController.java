package com.frigora.frigoraplatform.iam.interfaces.rest;

import com.frigora.frigoraplatform.iam.domain.services.UserCommandService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
public class ProfileController {
    private final UserCommandService users;

    public ProfileController(UserCommandService users) {
        this.users = users;
    }

    public record ProfileName(@NotBlank @Size(max = 100) String name) {}

    @PutMapping("/api/v1/users/me/profile")
    public ResponseEntity<ProfileName> update(Principal principal, @Valid @RequestBody ProfileName profile) {
        return ResponseEntity.of(users.updateDisplayName(principal.getName(), profile.name()).map(ProfileName::new));
    }
}
