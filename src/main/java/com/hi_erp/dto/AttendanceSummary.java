package com.hi_erp.dto;

public record AttendanceSummary(
        long total,                     // 전체 근태 건수
        long lateCount,                 // 지각 건수
        long earlyLeaveCount,           // 조퇴 건수
        long lateEmployeeCount,         // 지각한 직원 수
        long earlyLeaveEmployeeCount,   // 조퇴한 직원 수
        long notClockedInCount,         // 미출근 건수 (직원 × 날짜)
        long leaveCount                 // 휴가 건수 (직원 × 날짜)
) { }
