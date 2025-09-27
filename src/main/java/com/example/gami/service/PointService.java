package com.example.gami.service;

import com.example.gami.dto.PointHistoryResponse;
import org.springframework.data.domain.Page;

public interface PointService {

    Page<PointHistoryResponse> getPointHistory(Long userId, int page, int size);

    void deductPoints(Long userId, int points);
}
