package com.hi_erp.controller;

import com.hi_erp.dto.AttendanceResponse;
import com.hi_erp.dto.MessageResponse;
import com.hi_erp.dto.TodayAttendanceResponse;
import com.hi_erp.dto.WeeklyAttendanceResponse;
import com.hi_erp.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/attendance")
public class AttendanceApiController {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final AttendanceService attendanceService;

    /**
     * 로그인한 사용자의 근태 목록을 조회합니다.
     */
    @GetMapping
    public Page<AttendanceResponse> getAttendanceList(
            Authentication authentication,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,

            @RequestParam(required = false) Boolean late,
            @RequestParam(required = false) Boolean earlyLeave,

            @PageableDefault(
                    size = 20,
                    sort = "workDate",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        LocalDate end = (to != null) ? to : LocalDate.now(KST);
        LocalDate start = (from != null) ? from : end;

        if (start.isAfter(end)) {
            throw new IllegalArgumentException("시작일은 종료일보다 늦을 수 없습니다.");
        }

        return attendanceService.searchMyBoard(
                authentication.getName(),
                start,
                end,
                late,
                earlyLeave,
                pageable
        );
    }

    /**
     * 오늘의 출퇴근 기록을 조회합니다. 기록이 없으면 두 시간 모두 null입니다.
     */
    @GetMapping("/today")
    public TodayAttendanceResponse getTodayAttendance(Authentication authentication) {
        return TodayAttendanceResponse.from(
                attendanceService.getTodayAttendance(authentication.getName())
        );
    }

    /**
     * 출근 시간을 저장합니다.
     */
    @PostMapping("/clock-in")
    public MessageResponse clockIn(Authentication authentication) {
        attendanceService.clockIn(authentication.getName());

        return new MessageResponse("출근 처리가 완료되었습니다.");
    }

    /**
     * 퇴근 시간을 저장합니다.
     */
    @PostMapping("/clock-out")
    public MessageResponse clockOut(Authentication authentication) {
        attendanceService.clockOut(authentication.getName());

        return new MessageResponse("퇴근 처리가 완료되었습니다.");
    }

    /**
     * 주간 누적 근무 시간을 조회합니다.
     */
    @GetMapping("/weekly")
    public WeeklyAttendanceResponse getWeeklyAttendance(Authentication authentication) {
        return new WeeklyAttendanceResponse(
                attendanceService.getWeeklyTotalMinutes(authentication.getName())
        );
    }
}