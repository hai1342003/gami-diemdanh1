package com.example.gami.service.impl;

import com.example.gami.dto.AttendanceResponse;
import com.example.gami.dto.CheckinResponse;
import com.example.gami.entity.Attendance;
import com.example.gami.entity.ChangeType;
import com.example.gami.entity.PointHistory;
import com.example.gami.entity.User;
import com.example.gami.exception.BadRequestException;
import com.example.gami.exception.NotFoundException;
import com.example.gami.repository.AttendanceRepository;
import com.example.gami.repository.PointHistoryRepository;
import com.example.gami.repository.UserRepository;
import com.example.gami.service.AttendanceService;
import com.example.gami.util.AttendancePoints;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class AttendanceServiceImpl implements AttendanceService {

    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final PointHistoryRepository pointHistoryRepository;
    private final RedissonClient redissonClient;

    public AttendanceServiceImpl(UserRepository userRepository,
                             AttendanceRepository attendanceRepository,
                             PointHistoryRepository pointHistoryRepository,
                             RedissonClient redissonClient) {
        this.userRepository = userRepository;
        this.attendanceRepository = attendanceRepository;
        this.pointHistoryRepository = pointHistoryRepository;
        this.redissonClient = redissonClient;
    }


    @Override
    public List<AttendanceResponse> getAttendanceStatus(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("user not found"));
        YearMonth ym = YearMonth.now();

        String cacheKey = "attendance:status:" + userId + ":" + ym;

        RBucket<List<AttendanceResponse>> bucket = redissonClient.getBucket(cacheKey);
        List<AttendanceResponse> cached = bucket.get();
        if (cached != null) {
            return cached;
        }

        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<Attendance> attends = attendanceRepository.findByUserAndDateBetween(user, start, end);
        Map<Integer, Attendance> attendMap = attends.stream()
                .collect(Collectors.toMap(a -> a.getDate().getDayOfMonth(), a -> a));

        List<Attendance> sortedAttends = attends.stream()
                .sorted(Comparator.comparing(Attendance::getDate))
                .collect(Collectors.toList());

        Map<Integer, Integer> nthMap = new HashMap<>();
        int nth = 0;
        for (Attendance att : sortedAttends) {
            nth++;
            nthMap.put(att.getDate().getDayOfMonth(), nth);
        }

        int daysInMonth = ym.lengthOfMonth();
        List<AttendanceResponse> res = new ArrayList<>(daysInMonth);
        for (int d = 1; d <= daysInMonth; d++) {
            boolean checked = attendMap.containsKey(d);
            int pts = 0;
            if (checked) {
                int nthDay = nthMap.get(d);
                pts = AttendancePoints.pointsForNth(nthDay);
            }
            res.add(new AttendanceResponse(d, checked, pts));
        }

        bucket.set(res, 1, TimeUnit.HOURS);
        return res;
    }

    @Override
    @Transactional
    public CheckinResponse checkIn(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("user not found"));
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        LocalTime now = LocalTime.now(zone);

        boolean allowed = ( !now.isBefore(LocalTime.of(9,0)) && !now.isAfter(LocalTime.of(11,0)) )
                || ( !now.isBefore(LocalTime.of(19,0)) && !now.isAfter(LocalTime.of(21,0)) );
        if (!allowed) {
            throw new BadRequestException("Outside allowed check-in windows (09:00-11:00, 19:00-21:00)");
        }

        String lockKey = "attendance:lock:" + userId + ":" + today;
        RLock lock = redissonClient.getLock(lockKey);
        boolean locked = false;
        try {
            locked = lock.tryLock(3, 5, java.util.concurrent.TimeUnit.SECONDS);
            if (!locked) throw new BadRequestException("Try again");

            if (attendanceRepository.findByUserAndDate(user, today).isPresent()) {
                throw new BadRequestException("Already checked in today");
            }

            YearMonth ym = YearMonth.from(today);
            LocalDate start = ym.atDay(1);
            LocalDate end = ym.atEndOfMonth();

            long countThisMonth = attendanceRepository.countByUserAndDateBetween(user, start, end);
            if (countThisMonth >= 7) {
                throw new BadRequestException("Monthly check-in limit reached (7)");
            }

            int nth = (int) Math.min(countThisMonth + 1, 7);
            int earned = AttendancePoints.pointsForNth(nth);

            user.setPoints(user.getPoints() + earned);
            userRepository.save(user);

            Attendance a = Attendance.builder()
                    .user(user)
                    .date(today)
                    .pointsAwarded(earned)
                    .build();
            attendanceRepository.save(a);

            PointHistory ph = PointHistory.builder()
                    .user(user)
                    .changeType(ChangeType.ATTENDANCE_BONUS)
                    .points(earned)
                    .description("Attendance day " + nth)
                    .build();
            pointHistoryRepository.save(ph);

            String markKey = "attendance:mark:" + userId + ":" + ym + ":" + today.getDayOfMonth();
            RBucket<Boolean> bucket = redissonClient.getBucket(markKey);
            long seconds = java.time.Duration.between(
                    java.time.LocalDateTime.now(),
                    ym.atEndOfMonth().atTime(23, 59, 59)
            ).getSeconds();
            if (seconds <= 0) seconds = 86400;
            bucket.set(Boolean.TRUE, seconds, java.util.concurrent.TimeUnit.SECONDS);

            return new CheckinResponse(today, nth, earned, user.getPoints());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BadRequestException("Interrupted");
        } finally {
            if (locked) lock.unlock();
        }
    }

}
