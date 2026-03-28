package com.rs.doanmonhoc.repository;

import com.rs.doanmonhoc.model.OvertimeRequest;
import com.rs.doanmonhoc.model.OvertimeRequestStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OvertimeRequestRepository extends JpaRepository<OvertimeRequest, Long> {

    @Query(
            "SELECT r FROM OvertimeRequest r "
                    + "JOIN FETCH r.employee e "
                    + "LEFT JOIN FETCH e.department d "
                    + "LEFT JOIN FETCH r.reviewedBy rb "
                    + "WHERE e.id = :employeeId AND r.date BETWEEN :from AND :to "
                    + "ORDER BY r.date DESC, r.id DESC")
    List<OvertimeRequest> findMineBetween(
            @Param("employeeId") Integer employeeId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query(
            "SELECT r FROM OvertimeRequest r "
                    + "JOIN FETCH r.employee e "
                    + "LEFT JOIN FETCH e.department d "
                    + "LEFT JOIN FETCH r.reviewedBy rb "
                    + "WHERE r.status = :status AND r.date BETWEEN :from AND :to "
                    + "ORDER BY r.date ASC, e.employeeCode ASC")
    List<OvertimeRequest> findByStatusBetweenWithEmployee(
            @Param("status") OvertimeRequestStatus status,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query(
            "SELECT r FROM OvertimeRequest r "
                    + "JOIN FETCH r.employee e "
                    + "LEFT JOIN FETCH e.department d "
                    + "LEFT JOIN FETCH r.reviewedBy rb "
                    + "WHERE r.status = :status AND r.date BETWEEN :from AND :to "
                    + "AND d.id = :departmentId "
                    + "ORDER BY r.date ASC, e.employeeCode ASC")
    List<OvertimeRequest> findByStatusBetweenAndDepartmentIdWithEmployee(
            @Param("status") OvertimeRequestStatus status,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("departmentId") Integer departmentId);

    @Query(
            "SELECT r FROM OvertimeRequest r "
                    + "JOIN FETCH r.employee e "
                    + "LEFT JOIN FETCH e.department d "
                    + "LEFT JOIN FETCH r.reviewedBy rb "
                    + "WHERE r.id = :id")
    Optional<OvertimeRequest> findByIdWithEmployee(@Param("id") Long id);
}

