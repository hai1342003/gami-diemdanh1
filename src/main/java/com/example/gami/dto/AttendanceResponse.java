package com.example.gami.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AttendanceResponse {
    private int day;
    private boolean checked;
    private Integer pointsForDay;
}
