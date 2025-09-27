package com.example.gami.service.impl;

import com.example.gami.entity.AttendancePointConfig;
import com.example.gami.repository.AttendancePointConfigRepository;
import com.example.gami.service.AttendancePointService;
import org.springframework.stereotype.Service;

@Service
public class AttendancePointServiceImpl implements AttendancePointService {
    private final AttendancePointConfigRepository configRepository;

    public AttendancePointServiceImpl(AttendancePointConfigRepository configRepository) {
        this.configRepository = configRepository;
    }

    @Override
    public int getPointsForDay(int nth) {
        return configRepository.findById(nth)
                .map(AttendancePointConfig::getPoints)
                .orElse(0);
    }
}
