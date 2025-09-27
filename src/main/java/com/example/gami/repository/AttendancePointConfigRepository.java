package com.example.gami.repository;

import com.example.gami.entity.Attendance;
import com.example.gami.entity.AttendancePointConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendancePointConfigRepository extends JpaRepository<AttendancePointConfig, Integer> {
}
