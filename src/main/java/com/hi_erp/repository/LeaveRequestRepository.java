package com.hi_erp.repository;

import com.hi_erp.entity.LeaveRequest;
import com.hi_erp.entity.Users;
import com.hi_erp.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    // [근태 목록 계산용] 조회 기간과 겹치는 승인된 휴가
    @Query("""
        select lr from LeaveRequest lr join fetch lr.user
        where lr.status = com.hi_erp.enums.LeaveStatus.APPROVED
          and lr.startDate <= :to
          and lr.endDate >= :from
        """)
    List<LeaveRequest> findApprovedOverlapping(@Param("from") LocalDate from,
                                               @Param("to") LocalDate to);

    // [중복 방지] 같은 직원의 결재 중/승인된 휴가와 기간이 겹치는지
    @Query("""
        select count(lr) > 0 from LeaveRequest lr
        where lr.user = :user
          and lr.status in (com.hi_erp.enums.LeaveStatus.PENDING,
                            com.hi_erp.enums.LeaveStatus.APPROVED)
          and lr.startDate <= :end
          and lr.endDate >= :start
        """)
    boolean existsOverlapping(@Param("user") Users user,
                              @Param("start") LocalDate start,
                              @Param("end") LocalDate end);

    // 내 신청 목록
    Page<LeaveRequest> findByUserOrderByStartDateDesc(Users user, Pageable pageable);

    // 내 결재함: 내가 "지금 결재할 차례"인 신청만
    @Query(value = """
        select lr from LeaveRequest lr join fetch lr.user
        where lr.status = com.hi_erp.enums.LeaveStatus.PENDING
          and exists (
              select 1 from LeaveApproval a
              where a.leaveRequest = lr
                and a.approver = :approver
                and a.status = com.hi_erp.enums.ApprovalStatus.PENDING
                and a.stepOrder = (
                    select min(a2.stepOrder) from LeaveApproval a2
                    where a2.leaveRequest = lr
                      and a2.status = com.hi_erp.enums.ApprovalStatus.PENDING))
        order by lr.startDate asc
        """,
            countQuery = """
        select count(lr) from LeaveRequest lr
        where lr.status = com.hi_erp.enums.LeaveStatus.PENDING
          and exists (
              select 1 from LeaveApproval a
              where a.leaveRequest = lr
                and a.approver = :approver
                and a.status = com.hi_erp.enums.ApprovalStatus.PENDING
                and a.stepOrder = (
                    select min(a2.stepOrder) from LeaveApproval a2
                    where a2.leaveRequest = lr
                      and a2.status = com.hi_erp.enums.ApprovalStatus.PENDING))
        """)
    Page<LeaveRequest> findPendingFor(@Param("approver") Users approver, Pageable pageable);

    // 관리자 목록: 기간과 겹치는 휴가 + 상태 필터(선택)
    @Query(value = """
        select lr from LeaveRequest lr join fetch lr.user
        where lr.startDate <= :to
          and lr.endDate >= :from
          and (:status is null or lr.status = :status)
        order by lr.startDate desc, lr.id desc
        """,
            countQuery = """
        select count(lr) from LeaveRequest lr
        where lr.startDate <= :to
          and lr.endDate >= :from
          and (:status is null or lr.status = :status)
        """)
    Page<LeaveRequest> searchForAdmin(@Param("from") LocalDate from,
                                      @Param("to") LocalDate to,
                                      @Param("status") LeaveStatus status,
                                      Pageable pageable);
}