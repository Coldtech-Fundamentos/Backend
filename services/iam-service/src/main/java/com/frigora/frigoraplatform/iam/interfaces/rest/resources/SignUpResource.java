package com.frigora.frigoraplatform.iam.interfaces.rest.resources;

import com.frigora.frigoraplatform.iam.domain.model.valueobjects.Roles;

public record SignUpResource(String username, String password, Roles roles, @jakarta.validation.constraints.Size(max = 100) String name) {}
