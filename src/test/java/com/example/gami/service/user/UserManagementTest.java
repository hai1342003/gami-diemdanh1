package com.example.gami.service.user;

import com.example.gami.dto.UserRequest;
import com.example.gami.entity.User;
import com.example.gami.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class UserManagementTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createUser_success_createsNewUserAndReturnsResponse() throws Exception {
        UserRequest request = new UserRequest("newuser", "password123");
        String requestJson = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.username").value("newuser"))
                .andExpect(jsonPath("$.points").value(0))
                .andExpect(jsonPath("$.createdAt").exists());

        Optional<User> savedUser = userRepository.findByUsername("newuser");
        assertTrue(savedUser.isPresent());
        assertEquals("newuser", savedUser.get().getUsername());
        assertEquals(0, savedUser.get().getPoints());
        assertNotNull(savedUser.get().getCreatedAt());
    }

    @Test
    void createUser_usernameEmpty_throwsBadRequest() throws Exception {
        UserRequest request = new UserRequest("", "password123");
        String requestJson = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("username required"));
    }

    @Test
    void createUser_usernameExists_throwsBadRequest() throws Exception {
        User existingUser = User.builder()
                .username("existinguser")
                .password("pass")
                .points(0)
                .createdAt(LocalDateTime.now())
                .build();
        userRepository.save(existingUser);

        UserRequest request = new UserRequest("existinguser", "newpass");
        String requestJson = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("username exists"));
    }

    @Test
    void createUser_passwordNull_setsEmptyPassword() throws Exception {
        UserRequest request = new UserRequest("userwithnopass", null);
        String requestJson = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("userwithnopass"));

        Optional<User> savedUser = userRepository.findByUsername("userwithnopass");
        assertTrue(savedUser.isPresent());
        assertEquals("", savedUser.get().getPassword());
    }

    @Test
    void getUserProfile_success_returnsUserDetails() throws Exception {
        User user = User.builder()
                .username("profileuser")
                .password("pass")
                .points(100)
                .createdAt(LocalDateTime.now())
                .build();
        User saved = userRepository.save(user);

        mockMvc.perform(get("/api/users/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId().intValue()))
                .andExpect(jsonPath("$.username").value("profileuser"))
                .andExpect(jsonPath("$.points").value(100))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void getUserProfile_userNotFound_throwsNotFound() throws Exception {
        mockMvc.perform(get("/api/users/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("user not found"));
    }
}