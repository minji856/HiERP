package com.hi_erp.entity;

import com.hi_erp.enums.ApprovalStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "leave_approval",
        uniqueConstraints = @UniqueConstraint(columnNames = {"leave_request_id", "step_order"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LeaveApproval {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leave_request_id", nullable = false)
    private LeaveRequest leaveRequest;

    @Column(nullable = false)
    private int stepOrder;                      // 1차, 2차 ...

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_id", nullable = false)
    private Users approver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApprovalStatus status = ApprovalStatus.PENDING;

    private LocalDateTime decidedAt;

    @Column(length = 200)
    private String decisionComment;

    LeaveApproval(LeaveRequest leaveRequest, int stepOrder, Users approver) {
        this.leaveRequest = leaveRequest;
        this.stepOrder = stepOrder;
        this.approver = approver;
    }

    void approve(String comment) {
        this.status = ApprovalStatus.APPROVED;
        this.decidedAt = LocalDateTime.now();
        this.decisionComment = comment;
    }

    void reject(String comment) {
        if (comment == null || comment.isBlank()) {
            throw new IllegalStateException("반려 사유를 입력해 주세요.");
        }
        this.status = ApprovalStatus.REJECTED;
        this.decidedAt = LocalDateTime.now();
        this.decisionComment = comment;
    }
}