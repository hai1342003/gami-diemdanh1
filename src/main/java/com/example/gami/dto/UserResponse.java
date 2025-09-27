package com.example.gami.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class UserResponse implements Serializable {
    private Long id;
    private String username;
    private Integer points;
    private LocalDateTime createdAt;
}
