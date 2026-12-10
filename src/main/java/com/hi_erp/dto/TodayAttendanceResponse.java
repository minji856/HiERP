package com.hi_erp.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.hi_erp.entity.Attendance;

import java.time.LocalDateTime;

public record TodayAttendanceResponse(
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime clockInTime,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime clockOutTime
) {
    public static TodayAttendanceResponse from(Attendance attendance) {
        if (attendance == null) {
            return new TodayAttendanceResponse(null, null);
        }
        return new TodayAttendanceResponse(
                attendance.getClockInTime(),
                attendance.getClockOutTime()
        );
    }
}