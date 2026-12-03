package com.frigora.frigoraplatform.iam.domain.services;

import com.frigora.frigoraplatform.iam.domain.model.aggregates.User;
import com.frigora.frigoraplatform.iam.domain.model.commands.SignInCommand;
import com.frigora.frigoraplatform.iam.domain.model.commands.SignUpCommand;

import org.apache.commons.lang3.tuple.ImmutablePair;

import java.util.Optional;

/**
 * User command service
 *
 * <p>This interface represents the service to handle user commands.
 */
public interface UserCommandService {
    Optional<String> updateDisplayName(String username, String name);

    /**
     * Handle sign in command
     *
     * @param command the {@link SignInCommand} command
     * @return an {@link Optional} of {@link ImmutablePair} of {@link User} and {@link String}
     */
    Optional<ImmutablePair<User, String>> handle(SignInCommand command);

    /**
     * Handle sign up command
     *
     * @param command the {@link SignUpCommand} command
     * @return an {@link Optional} of {@link User} entity
     */
    Optional<User> handle(SignUpCommand command);
}
