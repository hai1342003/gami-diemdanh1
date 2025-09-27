package com.example.gami.util;

public class AttendancePoints {

    // Mapping điểm theo thứ tự check-in (1..7)
    private static final int[] POINTS = {1, 2, 3, 5, 8, 13, 21};

    /**
     * Get reward points for nth attendance (cap at 7).
     */
    public static int pointsForNth(int nth) {
        if (nth <= 0) return 0;
        if (nth > POINTS.length) nth = POINTS.length;
        return POINTS[nth - 1];
    }
}
