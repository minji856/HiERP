package com.hi_erp.dto;

import com.hi_erp.enums.LeaveType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// 관리자 직접 등록용
public record LeaveCreateRequest(
        @NotNull Long userId,
        @NotNull LeaveType type,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @Size(max = 200) String reason) {}