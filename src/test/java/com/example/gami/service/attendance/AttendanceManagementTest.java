package com.example.gami.service.attendance;

import com.example.gami.dto.UserRequest;
import com.example.gami.entity.Attendance;
import com.example.gami.entity.User;
import com.example.gami.repository.AttendanceRepository;
import com.example.gami.repository.PointHistoryRepository;
import com.example.gami.repository.UserRepository;
import com.example.gami.util.AttendancePoints;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.*;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Testcontainers
public class AttendanceManagementTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private PointHistoryRepository pointHistoryRepository;

    @Autowired
    private RedissonClient redissonClient;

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
        attendanceRepository.deleteAll();
        userRepository.deleteAll();
        pointHistoryRepository.deleteAll();
    }

    @Test
    void getAttendanceStatus_success_returnsMonthlyStatus() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(0)
                .createdAt(LocalDateTime.now())
                .build();
        user = userRepository.save(user);

        YearMonth ym = YearMonth.now();
        LocalDate day5 = ym.atDay(5);
        Attendance att = Attendance.builder()
                .user(user)
                .date(day5)
                .pointsAwarded(8)
                .createdAt(LocalDateTime.now())
                .build();
        attendanceRepository.save(att);

        mockMvc.perform(get("/api/attendance/{userId}", user.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(ym.lengthOfMonth()))
                .andExpect(jsonPath("$[4].day").value(5))
                .andExpect(jsonPath("$[4].checked").value(true))
                .andExpect(jsonPath("$[4].pointsForDay").value(8))
                .andExpect(jsonPath("$[0].day").value(1))
                .andExpect(jsonPath("$[0].checked").value(false))
                .andExpect(jsonPath("$[0].pointsForDay").value(1));
    }

    @Test
    void getAttendanceStatus_userNotFound_throwsNotFound() throws Exception {
        mockMvc.perform(get("/api/attendance/{userId}", 999L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("user not found"));
    }
    @Test
    void checkIn_success_withinTimeWindow_addsPointsAndAttendance() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(0)
                .createdAt(LocalDateTime.now())
                .build();
        user = userRepository.save(user);

        mockMvc.perform(post("/api/attendance/{userId}/checkin", user.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().string("Check-in thành công!"));

        LocalDate today = LocalDate.now();
        Optional<Attendance> attendance = attendanceRepository.findByUserAndDate(user, today);
        assertTrue(attendance.isPresent());
        assertEquals(1, attendance.get().getPointsAwarded());
        assertEquals(1, userRepository.findById(user.getId()).get().getPoints());
        assertEquals(1, pointHistoryRepository.count());
        RBucket<Boolean> bucket = redissonClient.getBucket("attendance:mark:" + user.getId() + ":" + YearMonth.now() + ":" + today.getDayOfMonth());
        assertTrue(bucket.get());
    }

    @Test
    void checkIn_outsideTimeWindow_throwsBadRequest() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(0)
                .createdAt(LocalDateTime.now())
                .build();
        user = userRepository.save(user);

        mockMvc.perform(post("/api/attendance/{userId}/checkin", user.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Outside allowed check-in windows (09:00-11:00, 19:00-21:00)"));
    }

    @Test
    void checkIn_alreadyCheckedIn_throwsBadRequest() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(0)
                .createdAt(LocalDateTime.now())
                .build();
        user = userRepository.save(user);

        // đã checkin
        Attendance attendance = Attendance.builder()
                .user(user)
                .date(LocalDate.now())
                .pointsAwarded(10)
                .createdAt(LocalDateTime.now())
                .build();
        attendanceRepository.save(attendance);

        mockMvc.perform(post("/api/attendance/{userId}/checkin", user.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Already checked in today"));

    }

    @Test
    void checkIn_exceedsMonthlyLimit_throwsBadRequest() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("pass")
                .points(0)
                .createdAt(LocalDateTime.now())
                .build();
        user = userRepository.save(user);

        YearMonth ym = YearMonth.now();
        for (int i = 1; i <= 7; i++) {
            Attendance att = Attendance.builder()
                    .user(user)
                    .date(ym.atDay(i))
                    .pointsAwarded(AttendancePoints.pointsForNth(i))
                    .createdAt(LocalDateTime.now())
                    .build();
            attendanceRepository.save(att);
        }

        LocalDate checkInDate = ym.atDay(8);
        mockMvc.perform(post("/api/attendance/{userId}/checkin", user.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Monthly check-in limit reached (7)"));
    }
}