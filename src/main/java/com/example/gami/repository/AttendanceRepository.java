package com.example.gami.repository;

import com.example.gami.entity.Attendance;
import com.example.gami.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByUserAndDate(User user, LocalDate date);

    List<Attendance> findByUserAndDateBetween(User user, LocalDate start, LocalDate end);

    long countByUserAndDateBetween(User user, LocalDate start, LocalDate end);
}
