package com.example.gami.controller;

import com.example.gami.dto.AttendanceResponse;
import com.example.gami.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    // API get danh sách trạng thái các ngày điểm danh
    @GetMapping("/{userId}")
    public ResponseEntity<List<AttendanceResponse>> getAttendanceStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(attendanceService.getAttendanceStatus(userId));
    }

    // API điểm danh
    @PostMapping("/{userId}/checkin")
    public ResponseEntity<String> checkIn(@PathVariable Long userId) {
        attendanceService.checkIn(userId);
        return ResponseEntity.ok("Check-in thành công!");
    }
}
