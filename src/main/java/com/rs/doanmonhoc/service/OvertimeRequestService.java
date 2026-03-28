package com.rs.doanmonhoc.service;

import com.rs.doanmonhoc.dto.OvertimeRequestCreateRequest;
import com.rs.doanmonhoc.dto.OvertimeRequestResponse;
import com.rs.doanmonhoc.dto.OvertimeRequestReviewRequest;
import com.rs.doanmonhoc.exception.BusinessException;
import com.rs.doanmonhoc.model.AttendanceLog;
import com.rs.doanmonhoc.model.Employee;
import com.rs.doanmonhoc.model.OvertimeLog;
import com.rs.doanmonhoc.model.OvertimeRequest;
import com.rs.doanmonhoc.model.OvertimeRequestStatus;
import com.rs.doanmonhoc.model.OvertimeType;
import com.rs.doanmonhoc.repository.AttendanceLogRepository;
import com.rs.doanmonhoc.repository.EmployeeRepository;
import com.rs.doanmonhoc.repository.OvertimeLogRepository;
import com.rs.doanmonhoc.repository.OvertimeRequestRepository;
import com.rs.doanmonhoc.security.AuthPrincipal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OvertimeRequestService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalTime OVERTIME_START = LocalTime.of(17, 0);
    private static final LocalTime OVERTIME_END = LocalTime.of(21, 0);

    private final OvertimeRequestRepository overtimeRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceLogRepository attendanceLogRepository;
    private final OvertimeLogRepository overtimeLogRepository;

    public OvertimeRequestService(
            OvertimeRequestRepository overtimeRequestRepository,
            EmployeeRepository employeeRepository,
            AttendanceLogRepository attendanceLogRepository,
            OvertimeLogRepository overtimeLogRepository) {
        this.overtimeRequestRepository = overtimeRequestRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceLogRepository = attendanceLogRepository;
        this.overtimeLogRepository = overtimeLogRepository;
    }

    @Transactional
    public OvertimeRequestResponse createMine(
            AuthPrincipal principal, OvertimeRequestCreateRequest req) {
        if (principal == null || principal.employeeId() == null) {
            throw new BusinessException("Thiếu thông tin nhân viên");
        }
        if (req == null || req.date() == null || req.startTime() == null || req.endTime() == null) {
            throw new BusinessException("Thiếu thông tin đăng ký OT");
        }
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BusinessException("Giờ kết thúc phải sau giờ bắt đầu");
        }

        // Bắt buộc phải có overlap với khung OT 17-21, nếu không thì đăng ký vô nghĩa.
        LocalTime overlapStart = req.startTime().isAfter(OVERTIME_START) ? req.startTime() : OVERTIME_START;
        LocalTime overlapEnd = req.endTime().isBefore(OVERTIME_END) ? req.endTime() : OVERTIME_END;
        if (!overlapEnd.isAfter(overlapStart)) {
            throw new BusinessException("Chỉ đăng ký OT trong khung 17:00–21:00");
        }

        Employee emp =
                employeeRepository
                        .findById(principal.employeeId())
                        .orElseThrow(() -> new BusinessException("Không tìm thấy nhân viên"));

        OvertimeRequest r = new OvertimeRequest();
        r.setEmployee(emp);
        r.setDate(req.date());
        r.setStartTime(req.startTime());
        r.setEndTime(req.endTime());
        r.setReason(req.reason());
        r.setStatus(OvertimeRequestStatus.PENDING);
        r.setCreatedAt(Instant.now());

        return toResponse(overtimeRequestRepository.save(r));
    }

    @Transactional(readOnly = true)
    public List<OvertimeRequestResponse> listMine(
            AuthPrincipal principal, LocalDate from, LocalDate to) {
        if (principal == null || principal.employeeId() == null) {
            throw new BusinessException("Thiếu thông tin nhân viên");
        }
        validateRange(from, to);
        return overtimeRequestRepository.findMineBetween(principal.employeeId(), from, to).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OvertimeRequestResponse> listPendingByScope(
            AuthPrincipal principal, LocalDate from, LocalDate to) {
        if (principal == null) {
            throw new BusinessException("Thiếu thông tin xác thực");
        }
        validateRange(from, to);
        List<OvertimeRequest> rows;
        if (principal.hasRole("ROLE_ADMIN")) {
            rows =
                    overtimeRequestRepository.findByStatusBetweenWithEmployee(
                            OvertimeRequestStatus.PENDING, from, to);
        } else if (principal.hasRole("ROLE_MANAGER")) {
            if (principal.departmentId() == null) {
                throw new BusinessException("Manager chưa gắn phòng ban");
            }
            rows =
                    overtimeRequestRepository.findByStatusBetweenAndDepartmentIdWithEmployee(
                            OvertimeRequestStatus.PENDING, from, to, principal.departmentId());
        } else {
            throw new BusinessException("Không có quyền xem đơn OT chờ duyệt");
        }

        return rows.stream()
                .map(this::toResponse)
                .sorted(
                        Comparator.comparing(OvertimeRequestResponse::date)
                                .thenComparing(OvertimeRequestResponse::employeeCode))
                .toList();
    }

    @Transactional
    public OvertimeRequestResponse review(
            AuthPrincipal principal, Long requestId, OvertimeRequestReviewRequest req) {
        if (principal == null || principal.employeeId() == null) {
            throw new BusinessException("Thiếu thông tin xác thực");
        }
        if (!principal.hasRole("ROLE_ADMIN") && !principal.hasRole("ROLE_MANAGER")) {
            throw new BusinessException("Không có quyền duyệt OT");
        }
        if (requestId == null || req == null || req.approved() == null) {
            throw new BusinessException("Tham số không hợp lệ");
        }

        OvertimeRequest r =
                overtimeRequestRepository
                        .findByIdWithEmployee(requestId)
                        .orElseThrow(() -> new BusinessException("Không tìm thấy đơn OT"));

        if (r.getStatus() != OvertimeRequestStatus.PENDING) {
            throw new BusinessException("Đơn OT không còn ở trạng thái chờ duyệt");
        }

        // Scope check cho Manager: chỉ duyệt trong phòng ban.
        if (principal.hasRole("ROLE_MANAGER")) {
            Integer managerDept = principal.departmentId();
            Integer targetDept =
                    r.getEmployee().getDepartment() != null ? r.getEmployee().getDepartment().getId() : null;
            if (managerDept == null || !managerDept.equals(targetDept)) {
                throw new BusinessException("Không có quyền duyệt OT ngoài phòng ban quản lý");
            }
        }

        Employee reviewer =
                employeeRepository
                        .findById(principal.employeeId())
                        .orElseThrow(() -> new BusinessException("Không tìm thấy người duyệt"));

        if (!req.approved()) {
            String reason = req.rejectReason() != null ? req.rejectReason().trim() : "";
            if (reason.isEmpty()) {
                reason = "Không duyệt";
            }
            r.setStatus(OvertimeRequestStatus.REJECTED);
            r.setRejectReason(reason);
            r.setReviewedBy(reviewer);
            r.setReviewedAt(Instant.now());
            r.setApprovedHours(null);
            return toResponse(overtimeRequestRepository.save(r));
        }

        // APPROVE: Cách A = min(requested, actual) trong khung 17-21.
        LocalDate date = r.getDate();
        List<AttendanceLog> dayLogs =
                attendanceLogRepository.findByEmployeeIdAndDateBetween(r.getEmployee().getId(), date, date);
        if (dayLogs == null || dayLogs.isEmpty()) {
            throw new BusinessException("Không có dữ liệu check-in/out trong ngày để duyệt OT");
        }

        double requestedHours = requestedHoursInOvertimeWindow(r.getStartTime(), r.getEndTime());
        if (requestedHours <= 0) {
            throw new BusinessException("Đơn OT không nằm trong khung 17:00–21:00");
        }

        double actualHours = actualOvertimeHoursFromAttendance(dayLogs, r.getStartTime(), r.getEndTime());
        double approvedHours = Math.min(requestedHours, actualHours);
        if (approvedHours <= 0) {
            throw new BusinessException("Không có thời gian OT thực tế trong khung đăng ký (17:00–21:00)");
        }

        // Idempotent theo ngày: xoá OT cũ rồi ghi OT mới theo số giờ duyệt.
        List<OvertimeLog> existing =
                overtimeLogRepository.findByEmployeeIdAndDateBetween(r.getEmployee().getId(), date, date);
        if (!existing.isEmpty()) {
            overtimeLogRepository.deleteAll(existing);
        }

        OvertimeLog ot = new OvertimeLog();
        ot.setEmployee(r.getEmployee());
        ot.setDate(date);
        ot.setHours(approvedHours);
        ot.setType(OvertimeType.NORMAL);
        ot.setApprovedBy(reviewer);
        ot.setApprovedAt(Instant.now());
        overtimeLogRepository.save(ot);

        r.setStatus(OvertimeRequestStatus.APPROVED);
        r.setRejectReason(null);
        r.setReviewedBy(reviewer);
        r.setReviewedAt(Instant.now());
        r.setApprovedHours(approvedHours);
        return toResponse(overtimeRequestRepository.save(r));
    }

    private static void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new BusinessException("Khoảng ngày không hợp lệ");
        }
    }

    private static double requestedHoursInOvertimeWindow(LocalTime start, LocalTime end) {
        LocalTime overlapStart = start.isAfter(OVERTIME_START) ? start : OVERTIME_START;
        LocalTime overlapEnd = end.isBefore(OVERTIME_END) ? end : OVERTIME_END;
        if (!overlapEnd.isAfter(overlapStart)) return 0.0;
        long mins = Duration.between(overlapStart, overlapEnd).toMinutes();
        return Math.max(0, mins) / 60.0;
    }

    private static double actualOvertimeHoursFromAttendance(
            List<AttendanceLog> dayLogs, LocalTime reqStart, LocalTime reqEnd) {
        // Cắt theo: (khung OT 17-21) ∩ (khung đăng ký)
        LocalTime windowStart = reqStart.isAfter(OVERTIME_START) ? reqStart : OVERTIME_START;
        LocalTime windowEnd = reqEnd.isBefore(OVERTIME_END) ? reqEnd : OVERTIME_END;
        if (!windowEnd.isAfter(windowStart)) return 0.0;

        double totalMinutes = 0.0;
        for (AttendanceLog l : dayLogs) {
            if (l.getCheckIn() == null || l.getCheckOut() == null) {
                continue;
            }
            LocalTime start = l.getCheckIn().atZone(ZONE).toLocalTime();
            LocalTime end = l.getCheckOut().atZone(ZONE).toLocalTime();

            LocalTime overlapStart = start.isAfter(windowStart) ? start : windowStart;
            LocalTime overlapEnd = end.isBefore(windowEnd) ? end : windowEnd;
            if (!overlapEnd.isAfter(overlapStart)) {
                continue;
            }
            long mins = Duration.between(overlapStart, overlapEnd).toMinutes();
            if (mins > 0) totalMinutes += mins;
        }

        long maxMins = Duration.between(windowStart, windowEnd).toMinutes();
        totalMinutes = Math.min(totalMinutes, maxMins);
        return totalMinutes / 60.0;
    }

    private OvertimeRequestResponse toResponse(OvertimeRequest r) {
        Employee e = r.getEmployee();
        String dept =
                e != null && e.getDepartment() != null ? e.getDepartment().getName() : null;
        Employee rb = r.getReviewedBy();
        Integer rbId = rb != null ? rb.getId() : null;
        String rbCode = rb != null ? rb.getEmployeeCode() : null;
        String rbName = rb != null ? rb.getFullName() : null;
        double requestedHours = requestedHoursInOvertimeWindow(r.getStartTime(), r.getEndTime());
        return new OvertimeRequestResponse(
                r.getId(),
                e != null ? e.getId() : null,
                e != null ? e.getEmployeeCode() : null,
                e != null ? e.getFullName() : null,
                dept,
                r.getDate(),
                r.getStartTime(),
                r.getEndTime(),
                requestedHours,
                r.getReason(),
                r.getStatus(),
                r.getApprovedHours(),
                rbId,
                rbCode,
                rbName,
                r.getReviewedAt(),
                r.getRejectReason(),
                r.getCreatedAt());
    }
}

