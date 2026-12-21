package com.hi_erp.dto;

import com.hi_erp.entity.LeaveRequest;
import com.hi_erp.enums.ApprovalStatus;
import com.hi_erp.enums.LeaveStatus;
import com.hi_erp.enums.LeaveType;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record LeaveResponse(
        Long id, String applicantName,
        LeaveType type, String typeTitle,
        LocalDate startDate, LocalDate endDate, double days,
        String reason, LeaveStatus status,
        List<Step> steps) {

    public record Step(int order, String approverName, ApprovalStatus status,
                       LocalDateTime decidedAt, String comment) {}

    public static LeaveResponse from(LeaveRequest lr) {
        return new LeaveResponse(
                lr.getId(), lr.getUser().getName(),
                lr.getType(), lr.getType().getTitle(),
                lr.getStartDate(), lr.getEndDate(), countDays(lr),
                lr.getReason(), lr.getStatus(),
                lr.getApprovals().stream()
                        .map(a -> new Step(a.getStepOrder(), a.getApprover().getName(),
                                a.getStatus(), a.getDecidedAt(), a.getDecisionComment()))
                        .toList());
    }

    // 휴가 일수: 반차는 0.5, 그 외는 주말 제외 일수 (공휴일 연동 시 함께 제외)
    private static double countDays(LeaveRequest lr) {
        if (lr.getType() == LeaveType.HALF_AM || lr.getType() == LeaveType.HALF_PM) return 0.5;
        return lr.getStartDate().datesUntil(lr.getEndDate().plusDays(1))
                .filter(d -> d.getDayOfWeek() != DayOfWeek.SATURDAY
                        && d.getDayOfWeek() != DayOfWeek.SUNDAY)
                .count();
    }
}