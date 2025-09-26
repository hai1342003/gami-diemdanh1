package com.example.gami.repository;

import com.example.gami.entity.PointHistory;
import com.example.gami.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointHistoryRepository extends JpaRepository<PointHistory, Long> {
    Page<PointHistory> findByUser(User user, Pageable pageable);
}
