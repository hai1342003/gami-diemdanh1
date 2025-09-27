package com.example.gami.util;

public class AttendancePoints {

    private static final int[] POINTS = {1, 2, 3, 5, 8, 13, 21};

    public static int pointsForNth(int nth) {
        if (nth <= 0) return 0;
        if (nth > POINTS.length) nth = POINTS.length;
        return POINTS[nth - 1];
    }
}
