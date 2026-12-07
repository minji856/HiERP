package com.hi_erp.exception;

import com.hi_erp.controller.AttendanceApiController;
import com.hi_erp.dto.MessageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = AttendanceApiController.class)
public class AttendanceApiExceptionHandler {

    /** 잘못된 요청 값 */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public MessageResponse handleBadRequest(IllegalArgumentException e) {
        return new MessageResponse(e.getMessage());
    }

    /** 이미 출근/퇴근 처리된 경우처럼 현재 상태와 충돌하는 요청 */
    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public MessageResponse handleConflict(IllegalStateException e) {
        return new MessageResponse(e.getMessage());
    }
}