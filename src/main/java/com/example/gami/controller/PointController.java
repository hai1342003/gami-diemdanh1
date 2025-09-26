package com.example.gami.controller;

import com.example.gami.dto.PointHistoryResponse;
import com.example.gami.dto.PointRequest;
import com.example.gami.service.PointService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointController {

    private final PointService pointService;

    // API lịch sử cộng điểm
    @GetMapping("/history/{userId}")
    public ResponseEntity<Page<PointHistoryResponse>> getPointHistory(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(pointService.getPointHistory(userId, page, size));
    }

    // API trừ điểm
    @PostMapping("/{userId}/deduct")
    public ResponseEntity<String> deductPoints(@PathVariable Long userId, @RequestBody PointRequest request) {
        pointService.deductPoints(userId, request.getPoints());
        return ResponseEntity.ok("Đã trừ điểm thành công!");
    }
}
