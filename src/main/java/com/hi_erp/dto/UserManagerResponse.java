package com.hi_erp.dto;

import com.hi_erp.entity.Users;

/**
 * 직원 검색 결과를 클라이언트(JavaScript)에 전달하기 위한 DTO입니다.
 *
 * @param id
 * @param name
 * @param email
 * @param managerId
 * @param managerName
 */
public record UserManagerResponse(
        Long id, String name, String email,
        Long managerId, String managerName) {

    public static UserManagerResponse from(Users u) {
        Users m = u.getManager();
        return new UserManagerResponse(
                u.getId(), u.getName(), u.getEmail(),
                m == null ? null : m.getId(),
                m == null ? null : m.getName());
    }
}