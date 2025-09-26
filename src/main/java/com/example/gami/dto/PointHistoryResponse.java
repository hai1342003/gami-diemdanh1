package com.example.gami.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class PointHistoryResponse {
    private Long id;
    private String changeType;
    private int points;
    private String description;
    private LocalDateTime createdAt;
}
