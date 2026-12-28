package com.hi_erp.service;

import com.hi_erp.dto.LeaveApplyRequest;
import com.hi_erp.dto.LeaveCreateRequest;
import com.hi_erp.dto.LeaveResponse;
import com.hi_erp.dto.UserManagerResponse;
import com.hi_erp.entity.LeaveRequest;
import com.hi_erp.entity.Users;
import com.hi_erp.enums.LeaveStatus;
import com.hi_erp.enums.LeaveType;
import com.hi_erp.repository.LeaveRequestRepository;
import com.hi_erp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final UserRepository userRepository;

    @Value("${app.leave.final-approver-email}")
    private String finalApproverEmail;

    //  주말만 있는 신청을 막습니다.
    private boolean hasWorkday(LocalDate start, LocalDate end) {
        return start.datesUntil(end.plusDays(1))
                .anyMatch(d -> d.getDayOfWeek() != DayOfWeek.SATURDAY
                        && d.getDayOfWeek() != DayOfWeek.SUNDAY);
    }

    // ===== 사원 =====

    // 휴가 신청: 결재선이 만들어지고 PENDING 상태로 저장됩니다.
    @Transactional
    public Long apply(String email, LeaveApplyRequest req) {
        Users user = findUser(email);
        LocalDate start = req.startDate();
        LocalDate end = req.endDate();

        if (end.isBefore(start)) {
            throw new IllegalStateException("종료일이 시작일보다 빠를 수 없습니다.");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new IllegalStateException("지난 날짜는 신청할 수 없습니다.");
        }
        if ((req.type() == LeaveType.HALF_AM || req.type() == LeaveType.HALF_PM) && !start.equals(end)) {
            throw new IllegalStateException("반차는 하루만 신청할 수 있습니다.");
        }
        if (!hasWorkday(start, end)) {
            throw new IllegalStateException("선택한 기간에 근무일(평일)이 없습니다.");
        }
        if (leaveRequestRepository.existsOverlapping(user, start, end)) {
            throw new IllegalStateException("해당 기간에 이미 신청했거나 등록된 휴가가 있습니다.");
        }

        LeaveRequest lr = LeaveRequest.applyByUser(user, start, end, req.type(), req.reason(),
                buildApprovalLine(user));
        return leaveRequestRepository.save(lr).getId();
    }

    // 신청자 본인 취소 (결재 진행 중일 때만)
    @Transactional
    public void cancelMine(Long leaveId, String email) {
        Users user = findUser(email);
        findLeave(leaveId).cancelByApplicant(user.getId());
    }

    @Transactional(readOnly = true)
    public Page<LeaveResponse> myRequests(String email, Pageable pageable) {
        return leaveRequestRepository.findByUserOrderByStartDateDesc(findUser(email), pageable)
                .map(LeaveResponse::from);
    }

    // ===== 결재자 =====

    @Transactional(readOnly = true)
    public Page<LeaveResponse> pendingForMe(String email, Pageable pageable) {
        return leaveRequestRepository.findPendingFor(findUser(email), pageable)
                .map(LeaveResponse::from);
    }

    // 승인/반려: 현재 차례의 지정 결재자만 가능 (검사는 엔티티 안에서)
    @Transactional
    public void decide(Long leaveId, String approverEmail, boolean approve, String comment) {
        Users approver = findUser(approverEmail);
        findLeave(leaveId).decide(approver, approve, comment);      // 더티체킹으로 반영
    }

    // ===== 관리자 =====

    // 직접 등록: 결재 없이 바로 확정
    @Transactional
    public Long createByAdmin(LeaveCreateRequest req, String adminEmail) {
        Users user = userRepository.findById(req.userId())
                .orElseThrow(() -> new IllegalStateException("사용자를 찾을 수 없습니다."));

        LocalDate start = req.startDate();
        LocalDate end = req.endDate();

        if (end.isBefore(start)) {
            throw new IllegalStateException("종료일이 시작일보다 빠를 수 없습니다.");
        }
        if ((req.type() == LeaveType.HALF_AM || req.type() == LeaveType.HALF_PM) && !start.equals(end)) {
            throw new IllegalStateException("반차는 하루만 등록할 수 있습니다.");
        }
        if (!hasWorkday(start, end)) {
            throw new IllegalStateException("선택한 기간에 근무일(평일)이 없습니다.");
        }
        if (leaveRequestRepository.existsOverlapping(user, start, end)) {
            throw new IllegalStateException("해당 기간에 이미 신청했거나 등록된 휴가가 있습니다.");
        }

        LeaveRequest lr = LeaveRequest.registerByAdmin(user, start, end,
                req.type(), req.reason(), adminEmail);
        return leaveRequestRepository.save(lr).getId();
    }

    // 관리자 휴가 목록 (기간과 겹치는 건, 상태 필터는 선택)
    @Transactional(readOnly = true)
    public Page<LeaveResponse> listAdmin(LocalDate from, LocalDate to,
                                              LeaveStatus status, Pageable pageable) {
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return leaveRequestRepository.searchForAdmin(from, to, status, unsorted)
                .map(LeaveResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<UserManagerResponse> searchForAdmin(String keyword, Pageable pageable) {
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        String k = (keyword == null) ? "" : keyword.trim();
        return userRepository.searchForAdmin(k, unsorted).map(UserManagerResponse::from);
    }

    // 관리자 취소 (이미 승인된 휴가 포함)
    @Transactional
    public void cancelByAdmin(Long leaveId) {
        LeaveRequest lr = findLeave(leaveId);
        if (lr.getStatus() == LeaveStatus.CANCELED || lr.getStatus() == LeaveStatus.REJECTED) {
            throw new IllegalStateException("이미 취소되었거나 반려된 신청입니다.");
        }
        lr.cancelByAdmin();
    }

    // ===== 내부 =====

    // 결재선: 1차 = 직속 상사, 2차 = 최종 결재자 (본인 제외, 중복 제거)
    private List<Users> buildApprovalLine(Users applicant) {
        List<Users> line = new ArrayList<>();
        if (applicant.getManager() != null) {
            line.add(applicant.getManager());
        }
        line.add(userRepository.findByEmail(finalApproverEmail)
                .orElseThrow(() -> new IllegalStateException("최종 결재자가 설정되어 있지 않습니다.")));

        Set<Long> seen = new HashSet<>();
        return line.stream()
                .filter(u -> u.getId() != applicant.getId())   // 본인 결재 금지
                .filter(u -> seen.add(u.getId()))                    // 상사 = 최종 결재자면 한 번만
                .toList();
    }

    private Users findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("사용자를 찾을 수 없습니다."));
    }

    private LeaveRequest findLeave(Long id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("휴가 신청을 찾을 수 없습니다."));
    }
}