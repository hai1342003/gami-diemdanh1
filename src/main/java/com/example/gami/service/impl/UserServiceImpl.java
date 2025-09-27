package com.example.gami.service.impl;

import com.example.gami.dto.UserRequest;
import com.example.gami.dto.UserResponse;
import com.example.gami.entity.User;
import com.example.gami.exception.BadRequestException;
import com.example.gami.exception.NotFoundException;
import com.example.gami.repository.UserRepository;
import com.example.gami.service.UserService;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    private final RedissonClient redissonClient;

    public UserServiceImpl(UserRepository userRepository, RedissonClient redissonClient) {
        this.userRepository = userRepository;
        this.redissonClient = redissonClient;
    }

    @Override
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

    @Override
    public UserResponse getUserProfile(Long id) {
        String cacheKey = "user:profile:" + id;
        RBucket<UserResponse> bucket = redissonClient.getBucket(cacheKey);

        UserResponse cached = bucket.get();
        if (cached != null) {
            return cached;
        }

        User u = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("user not found"));
        UserResponse dto = toDto(u);

        bucket.set(dto, 5, TimeUnit.MINUTES);

        return dto;
    }

    // mapper
    private UserResponse toDto(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getPoints(), u.getCreatedAt());
    }
}
