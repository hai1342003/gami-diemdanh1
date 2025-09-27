package com.example.gami.service;

import com.example.gami.dto.AttendanceResponse;
import com.example.gami.dto.CheckinResponse;

import java.util.List;

public interface AttendanceService {

    List<AttendanceResponse> getAttendanceStatus(Long userId);

    CheckinResponse checkIn(Long userId);
}
