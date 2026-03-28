package com.rs.doanmonhoc.controller;

import com.rs.doanmonhoc.dto.OvertimeRequestCreateRequest;
import com.rs.doanmonhoc.dto.OvertimeRequestResponse;
import com.rs.doanmonhoc.dto.OvertimeRequestReviewRequest;
import com.rs.doanmonhoc.security.AuthPrincipal;
import com.rs.doanmonhoc.service.OvertimeRequestService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/overtime/requests")
public class OvertimeRequestController {

    private final OvertimeRequestService overtimeRequestService;

    public OvertimeRequestController(OvertimeRequestService overtimeRequestService) {
        this.overtimeRequestService = overtimeRequestService;
    }

    /** Nhân viên tạo đơn OT cho chính mình. */
    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_EMPLOYEE','ROLE_MANAGER','ROLE_ADMIN')")
    public OvertimeRequestResponse create(
            @Valid @RequestBody OvertimeRequestCreateRequest req,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return overtimeRequestService.createMine(principal, req);
    }

    /** Nhân viên xem danh sách đơn OT của mình theo khoảng ngày. */
    @GetMapping("/mine")
    @PreAuthorize("hasAnyAuthority('ROLE_EMPLOYEE','ROLE_MANAGER','ROLE_ADMIN')")
    public List<OvertimeRequestResponse> mine(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return overtimeRequestService.listMine(principal, from, to);
    }

    /** Quản lý/Admin xem đơn OT chờ duyệt theo phạm vi. */
    @GetMapping("/pending")
    @PreAuthorize("hasAnyAuthority('ROLE_MANAGER','ROLE_ADMIN')")
    public List<OvertimeRequestResponse> pending(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return overtimeRequestService.listPendingByScope(principal, from, to);
    }

    /** Duyệt/từ chối đơn OT. Khi duyệt sẽ ghi overtime_logs theo Cách A. */
    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyAuthority('ROLE_MANAGER','ROLE_ADMIN')")
    public OvertimeRequestResponse review(
            @PathVariable("id") Long id,
            @Valid @RequestBody OvertimeRequestReviewRequest req,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return overtimeRequestService.review(principal, id, req);
    }
}

