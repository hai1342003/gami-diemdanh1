package com.example.gami.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;

@Data
@AllArgsConstructor
public class CheckinResponse {
    private LocalDate date;
    private int nth;
    private int earned;
    private int totalPoints;
}
