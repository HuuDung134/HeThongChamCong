package com.rs.doanmonhoc.dto;

import com.rs.doanmonhoc.model.OvertimeRequestStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record OvertimeRequestResponse(
        Long id,
        Integer employeeId,
        String employeeCode,
        String fullName,
        String departmentName,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        Double requestedHours,
        String reason,
        OvertimeRequestStatus status,
        Double approvedHours,
        Integer reviewedByEmployeeId,
        String reviewedByEmployeeCode,
        String reviewedByFullName,
        Instant reviewedAt,
        String rejectReason,
        Instant createdAt) {}

