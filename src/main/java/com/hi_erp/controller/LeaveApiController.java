package com.hi_erp.controller;

import com.hi_erp.dto.ApprovalDecisionRequest;
import com.hi_erp.dto.LeaveApplyRequest;
import com.hi_erp.dto.LeaveResponse;
import com.hi_erp.service.LeaveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
public class LeaveApiController {

    private final LeaveService leaveService;

    // 신청: POST /api/leaves
    @PostMapping
    public ResponseEntity<Map<String, Long>> apply(@Valid @RequestBody LeaveApplyRequest req,
                                                   Principal principal) {
        Long id = leaveService.apply(principal.getName(), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    // 내 신청 목록: GET /api/leaves/my?page=0&size=10
    @GetMapping("/my")
    public PagedModel<LeaveResponse> my(Principal principal,
                                        @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(leaveService.myRequests(principal.getName(), pageable));
    }

    // 내 결재함(내가 결재할 차례): GET /api/leaves/pending
    @GetMapping("/pending")
    public PagedModel<LeaveResponse> pending(Principal principal,
                                             @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(leaveService.pendingForMe(principal.getName(), pageable));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<Void> approve(@PathVariable Long id,
                                        @Valid @RequestBody(required = false) ApprovalDecisionRequest req,
                                        Principal principal) {
        leaveService.decide(id, principal.getName(), true, req == null ? null : req.comment());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Void> reject(@PathVariable Long id,
                                       @Valid @RequestBody ApprovalDecisionRequest req,
                                       Principal principal) {
        leaveService.decide(id, principal.getName(), false, req.comment());
        return ResponseEntity.ok().build();
    }

    // 신청자 본인 취소 (결재 진행 중일 때만)
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable Long id, Principal principal) {
        leaveService.cancelMine(id, principal.getName());
        return ResponseEntity.ok().build();
    }
}