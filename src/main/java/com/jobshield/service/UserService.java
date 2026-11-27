package com.jobshield.service;

import com.jobshield.model.User;
import com.jobshield.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * UserService — Handles user registration, BCrypt password hashing, and credential verification.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registers a new user. Returns the created User or throws an IllegalArgumentException.
     */
    @Transactional
    public User registerUser(String username, String rawPassword) {
        if (username == null || username.trim().length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters long.");
        }
        if (rawPassword == null || rawPassword.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters long.");
        }

        String trimmedUsername = username.trim();
        if (userRepository.existsByUsernameIgnoreCase(trimmedUsername)) {
            throw new IllegalArgumentException("That username is already taken. Please choose another.");
        }

        String passwordHash = passwordEncoder.encode(rawPassword);
        User user = new User(trimmedUsername, passwordHash);
        return userRepository.save(user);
    }

    /**
     * Verifies user credentials. Returns the User if valid, or Optional.empty() if invalid.
     */
    public Optional<User> authenticateUser(String username, String rawPassword) {
        if (username == null || rawPassword == null) {
            return Optional.empty();
        }

        Optional<User> userOpt = userRepository.findByUsernameIgnoreCase(username.trim());
        if (userOpt.isPresent() && passwordEncoder.matches(rawPassword, userOpt.get().getPasswordHash())) {
            return userOpt;
        }
        return Optional.empty();
    }
}
