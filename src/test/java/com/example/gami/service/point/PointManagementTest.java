package com.example.gami.service.point;

import com.example.gami.entity.PointHistory;
import com.example.gami.entity.User;
import com.example.gami.repository.PointHistoryRepository;
import com.example.gami.repository.UserRepository;
import com.example.gami.entity.ChangeType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.*;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Testcontainers
@ExtendWith(MockitoExtension.class)
public class PointManagementTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PointHistoryRepository pointHistoryRepository;

    @Mock
    private Clock clock;

    @Container
    private static final GenericContainer<?> redisContainer = new GenericContainer<>("redis:6.2")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.redis.host", redisContainer::getHost);
        registry.add("spring.redis.port", redisContainer::getFirstMappedPort);
    }

    @BeforeEach
    void setUp() {
        pointHistoryRepository.deleteAll();
        userRepository.deleteAll();

        // Mock Clock để cố định createdAt
        LocalDateTime mockTime = LocalDateTime.of(2025, 9, 27, 19, 0);
        Instant mockInstant = mockTime.toInstant(ZoneOffset.UTC);
        lenient().when(clock.instant()).thenReturn(mockInstant);
        lenient().when(clock.getZone()).thenReturn(ZoneId.systemDefault());
    }

    @Test
    void getPointHistory_success_returnsPagedHistory() throws Exception {
        // Arrange
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(50)
                .createdAt(LocalDateTime.now(clock))
                .build();
        user = userRepository.save(user);

        PointHistory ph1 = PointHistory.builder()
                .user(user)
                .changeType(ChangeType.ATTENDANCE_BONUS)
                .points(10)
                .description("check-in")
                .createdAt(LocalDateTime.now(clock))
                .build();
        PointHistory ph2 = PointHistory.builder()
                .user(user)
                .changeType(ChangeType.DEDUCTION)
                .points(-5)
                .description("Deduct by system")
                .createdAt(LocalDateTime.now(clock))
                .build();
        pointHistoryRepository.save(ph1);
        pointHistoryRepository.save(ph2);

        // Act
        mockMvc.perform(get("/api/points/history/{userId}", user.getId())
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].changeType").value("ATTENDANCE_BONUS"))
                .andExpect(jsonPath("$.content[0].points").value(10))
                .andExpect(jsonPath("$.content[0].description").value("check-in"))
                .andExpect(jsonPath("$.content[1].changeType").value("DEDUCTION"))
                .andExpect(jsonPath("$.content[1].points").value(-5))
                .andExpect(jsonPath("$.content[1].description").value("Deduct by system"));

        // Assert DB
        Page<PointHistory> page = pointHistoryRepository.findByUser(user, PageRequest.of(0, 10));
        assertEquals(2, page.getContent().size());
    }

    @Test
    void getPointHistory_userNotFound_throwsNotFound() throws Exception {
        mockMvc.perform(get("/api/points/history/{userId}", 999L)
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("user not found"));
    }

    @Test
    void deductPoints_success_deductsAndSavesHistory() throws Exception {
        // Arrange
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(50)
                .createdAt(LocalDateTime.now(clock))
                .build();
        user = userRepository.save(user);

        Map<String, Object> request = Map.of("points", 20, "reason", "Test deduction");

        // Act
        mockMvc.perform(post("/api/points/{userId}/deduct", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().string("Đã trừ điểm thành công!"));

        // Assert
        User updatedUser = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(30, updatedUser.getPoints());
        Page<PointHistory> history = pointHistoryRepository.findByUser(user, PageRequest.of(0, 10));
        assertEquals(1, history.getContent().size());
        PointHistory ph = history.getContent().get(0);
        assertEquals(ChangeType.DEDUCTION, ph.getChangeType());
        assertEquals(-20, ph.getPoints());
        assertEquals("Deduct by system", ph.getDescription());
    }

    @Test
    void deductPoints_userNotFound_throwsNotFound() throws Exception {
        Map<String, Object> request = Map.of("points", 20, "reason", "Test deduction");

        mockMvc.perform(post("/api/points/{userId}/deduct", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("user not found"));
    }

    @Test
    void deductPoints_insufficientPoints_throwsBadRequest() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(10)
                .createdAt(LocalDateTime.now(clock))
                .build();
        user = userRepository.save(user);

        Map<String, Object> request = Map.of("points", 20, "reason", "Test deduction");

        mockMvc.perform(post("/api/points/{userId}/deduct", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("insufficient points"));
    }

    @Test
    void deductPoints_pointsLessThanOrEqualZero_throwsBadRequest() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(50)
                .createdAt(LocalDateTime.now(clock))
                .build();
        user = userRepository.save(user);

        Map<String, Object> request = Map.of("points", 0, "reason", "Test deduction");

        mockMvc.perform(post("/api/points/{userId}/deduct", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("points must be > 0"));
    }
}