package com.example.gami.service.impl;

import com.example.gami.dto.PointHistoryResponse;
import com.example.gami.entity.ChangeType;
import com.example.gami.entity.PointHistory;
import com.example.gami.entity.User;
import com.example.gami.exception.BadRequestException;
import com.example.gami.exception.NotFoundException;
import com.example.gami.repository.PointHistoryRepository;
import com.example.gami.repository.UserRepository;
import com.example.gami.service.PointService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PointServiceImpl implements PointService {

    private final UserRepository userRepository;
    private final PointHistoryRepository pointHistoryRepository;

    public PointServiceImpl(UserRepository userRepository, PointHistoryRepository pointHistoryRepository) {
        this.userRepository = userRepository;
        this.pointHistoryRepository = pointHistoryRepository;
    }

    @Override
    public Page<PointHistoryResponse> getPointHistory(Long userId, int page, int size) {
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("user not found"));
        Pageable pageable = PageRequest.of(page, size);
        Page<PointHistory> p = pointHistoryRepository.findByUser(user, pageable);
        return p.map(ph -> new PointHistoryResponse(ph.getId(), ph.getChangeType().name(), ph.getPoints(), ph.getDescription(), ph.getCreatedAt()));
    }

    @Override
    @Transactional
    public void deductPoints(Long userId, int points) {
        if (points <= 0) throw new BadRequestException("points must be > 0");
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("user not found"));
        if (user.getPoints() < points) throw new BadRequestException("insufficient points");
        user.setPoints(user.getPoints() - points);
        userRepository.save(user);

        PointHistory ph = PointHistory.builder()
                .user(user)
                .changeType(ChangeType.DEDUCTION)
                .points(-points)
                .description("Deduct by system")
                .build();
        pointHistoryRepository.save(ph);
    }
}
