package com.example.gami.service;

import com.example.gami.dto.UserRequest;
import com.example.gami.dto.UserResponse;
import com.example.gami.entity.User;
import com.example.gami.exception.BadRequestException;
import com.example.gami.exception.NotFoundException;
import com.example.gami.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UserResponse createUser(UserRequest req) {
        if (req.getUsername() == null || req.getUsername().trim().isEmpty()) {
            throw new BadRequestException("username required");
        }
        userRepository.findByUsername(req.getUsername()).ifPresent(u -> {
            throw new BadRequestException("username exists");
        });

        User u = User.builder()
                .username(req.getUsername().trim())
                .password(req.getPassword() == null ? "" : req.getPassword()) // Bcrypt
                .points(0)
                .createdAt(LocalDateTime.now())
                .build();
        User saved = userRepository.save(u);
        return toDto(saved);
    }

    public UserResponse getUserProfile(Long id) {
        User u = userRepository.findById(id).orElseThrow(() -> new NotFoundException("user not found"));
        return toDto(u);
    }

    // mapper
    private UserResponse toDto(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getPoints(), u.getCreatedAt());
    }

    // helper for other services
    public User getUserEntity(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("user not found"));
    }
}
