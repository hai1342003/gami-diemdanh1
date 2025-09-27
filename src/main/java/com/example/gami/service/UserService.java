package com.example.gami.service;

import com.example.gami.dto.UserRequest;
import com.example.gami.dto.UserResponse;
import com.example.gami.entity.User;

public interface UserService {

    UserResponse createUser(UserRequest req);

    UserResponse getUserProfile(Long id);
}
