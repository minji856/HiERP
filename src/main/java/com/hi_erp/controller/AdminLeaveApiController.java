package com.hi_erp.controller;

import com.hi_erp.dto.LeaveCreateRequest;
import com.hi_erp.dto.LeaveResponse;
import com.hi_erp.dto.UserManagerResponse;
import com.hi_erp.enums.LeaveStatus;
import com.hi_erp.service.LeaveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/leaves")
@RequiredArgsConstructor
public class AdminLeaveApiController {

    private final LeaveService leaveService;

    // 목록: GET /api/admin/leaves?from=2026-12-01&to=2027-02-28&status=APPROVED&page=0&size=20
    @GetMapping
    public PagedModel<LeaveResponse> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) LeaveStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        LocalDate start = (from != null) ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate end = (to != null) ? to : start.plusMonths(3).minusDays(1);
        if (start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "시작일이 종료일보다 늦을 수 없습니다.");
        }
        return new PagedModel<>(leaveService.listAdmin(start, end, status, pageable));
    }

    // 직접 등록(바로 확정): POST /api/admin/leaves
    @PostMapping
    public ResponseEntity<Map<String, Long>> create(@Valid @RequestBody LeaveCreateRequest req,
                                                    Principal principal) {
        Long id = leaveService.createByAdmin(req, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    // 취소: PATCH /api/admin/leaves/5/cancel
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        leaveService.cancelByAdmin(id);
        return ResponseEntity.ok().build();
    }

    // GET /api/admin/leaves/users?keyword=김&page=0&size=20
    @GetMapping("/users")
    public PagedModel<UserManagerResponse> findUsers(
            @RequestParam(defaultValue = "") String keyword,
            @PageableDefault(size = 50) Pageable pageable) {
        return new PagedModel<>(leaveService.searchForAdmin(keyword, pageable));
    }
}