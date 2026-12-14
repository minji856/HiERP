
package com.hi_erp.entity;

import com.hi_erp.enums.Gender;
import com.hi_erp.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 사원 정보를 나타내는 엔티티 클래스입니다.
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class Users {

    // =========================
    // 기본 정보
    // =========================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "birth_day")
    private LocalDate birthDay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Gender gender;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String phoneNum;

    private String imageUrl;

    // =========================
    // 권한 및 계정 상태
    // =========================

    // Enum 이름을 문자열로 저장 (ORDINAL은 순서 변경 시 데이터 꼬임 위험 있음)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Role role = Role.USER;


    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = false;

    // 임시 비밀번호 여부 플래그 (기본값 false)
    // 빌더 사용 시에도 기본값(false) 유지
    @Builder.Default
    private boolean tempPassword = false;

    // =========================
    // 조직 정보
    // =========================

    // 직속 상사 (1차 결재자)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private Users manager;

    // =========================
    // 생성 및 이메일 재전송 정보
    // =========================

    @CreationTimestamp
    private Timestamp createDate;

    @Column(name = "resend_count", nullable = false)
    @Builder.Default
    private int resendCount = 0;

    @Column(name = "last_resend_at")
    private LocalDateTime lastResendAt;

    // =========================
    // 생성 메서드
    // =========================

    // 일반 회원가입
    public static Users createDefaultUser(
            String name,
            LocalDate birthday,
            Gender gender,
            String email,
            String password,
            String phoneNum,
            String imageUrl
    ) {
        return Users.builder()
                .name(name)
                .birthDay(birthday)
                .gender(gender)
                .email(email)
                .password(password)
                .phoneNum(phoneNum)
                .imageUrl(imageUrl)
                .role(Role.USER)
                .enabled(false)
                .tempPassword(false)
                .build();
    }

    // =========================
    // 계정 상태 변경
    // =========================

    // 계정 활성화
    public void enableAccount() {
        this.enabled = true;
    }

    // 계정 비활성화
    public void disableAccount() {
        this.enabled = false;
    }

    public void updateRole(Role newRole) {
        if (newRole == null) {
            throw new IllegalArgumentException("권한은 비어있을 수 없습니다.");
        }
        this.role = newRole;
    }

    // =========================
    // 비밀번호 관리
    // =========================

    public void updatePassword(
            String password,
            PasswordEncoder passwordEncoder
    ) {
        this.password = passwordEncoder.encode(password);
    }

    // 임시 비밀번호 해제
    public void changeTempPassword(String newEncryptedPassword) {
        this.password = newEncryptedPassword;
        this.tempPassword = false;
    }

    // 임시 비밀번호 발급
    public void tempPassword(String tempEncryptedPassword) {
        this.password = tempEncryptedPassword;
        this.tempPassword = true;
    }

    // =========================
    // 조직 관리
    // =========================

    public void assignManager(Users manager) {
        this.manager = manager;
    }

    // =========================
    // 이메일 재전송 관리
    // =========================

    public void increaseResendCount(LocalDateTime now) {
        this.resendCount++;
        this.lastResendAt = now;
    }

    public void resetResendCount() {
        this.resendCount = 0;
    }
}
