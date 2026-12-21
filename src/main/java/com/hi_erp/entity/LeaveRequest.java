package com.hi_erp.entity;

import com.hi_erp.enums.ApprovalStatus;
import com.hi_erp.enums.LeaveStatus;
import com.hi_erp.enums.LeaveType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "leave_request",
        indexes = @Index(name = "idx_leave_period", columnList = "start_date, end_date"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LeaveRequest {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private Users user;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;          // 하루짜리는 startDate == endDate

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveStatus status;         // 승인된 건만 근태에 반영

    @Column(length = 200)
    private String reason;

    @Version
    private Long version;               // 두 결재자가 동시에 처리하는 경우 충돌 감지

    @Column(length = 100)
    private String registeredBy;      // 관리자 직접 등록 시 등록한 관리자 (사원 신청 건은 null)

    @OneToMany(mappedBy = "leaveRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stepOrder asc")
    private List<LeaveApproval> approvals = new ArrayList<>();

    // 관리자 직접 등록: 결재 없이 바로 확정
    public LeaveRequest(Users user, LocalDate startDate, LocalDate endDate,
                        LeaveType type, String reason) {
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("종료일이 시작일보다 빠를 수 없습니다.");
        }
        this.user = user;
        this.startDate = startDate;
        this.endDate = endDate;
        this.type = type;
        this.reason = reason;
        this.status = LeaveStatus.APPROVED;
    }

    // 관리자 직접 등록: 결재 없이 바로 확정
    public static LeaveRequest registerByAdmin(Users user, LocalDate start, LocalDate end,
                                               LeaveType type, String reason, String adminEmail) {
        LeaveRequest lr = new LeaveRequest(user, start, end, type, reason);   // 기존 생성자는 APPROVED
        lr.registeredBy = adminEmail;
        return lr;
    }

    // 사원 신청: 결재선이 있으면 PENDING, 없으면 바로 확정
    public static LeaveRequest applyByUser(Users user, LocalDate start, LocalDate end,
                                     LeaveType type, String reason, List<Users> approvers) {
        LeaveRequest lr = new LeaveRequest(user, start, end, type, reason);
        if (approvers.isEmpty()) return lr;

        lr.status = LeaveStatus.PENDING;
        int order = 1;
        for (Users approver : approvers) {
            lr.approvals.add(new LeaveApproval(lr, order++, approver));
        }
        return lr;
    }

    // 결재 처리: 현재 차례의 결재자만 가능
    public void decide(Users approver, boolean approve, String comment) {
        if (status != LeaveStatus.PENDING) {
            throw new IllegalStateException("이미 처리된 휴가 신청입니다.");
        }
        LeaveApproval current = approvals.stream()
                .filter(a -> a.getStatus() == ApprovalStatus.PENDING)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("결재할 단계가 없습니다."));

        if (current.getApprover().getId() != approver.getId()) {
            throw new IllegalStateException("현재 결재 차례가 아닙니다.");
        }

        if (approve) {
            current.approve(comment);
            boolean allApproved = approvals.stream()
                    .allMatch(a -> a.getStatus() == ApprovalStatus.APPROVED);
            if (allApproved) this.status = LeaveStatus.APPROVED;      // 최종 승인 → 확정
        } else {
            current.reject(comment);
            this.status = LeaveStatus.REJECTED;
        }
    }

    // 신청자 본인 취소: 결재 진행 중일 때만
    public void cancelByApplicant(Long userId) {
        if (userId == null || user.getId() != userId) {
            throw new IllegalStateException("본인의 신청만 취소할 수 있습니다.");
        }
        if (status != LeaveStatus.PENDING) {
            throw new IllegalStateException("결재 진행 중인 신청만 취소할 수 있습니다.");
        }
        this.status = LeaveStatus.CANCELED;
    }

    // 관리자 취소: 이력을 남기기 위해 삭제하지 않고 CANCELED로 저장
    public void cancelByAdmin() {
        this.status = LeaveStatus.CANCELED;
    }
}
