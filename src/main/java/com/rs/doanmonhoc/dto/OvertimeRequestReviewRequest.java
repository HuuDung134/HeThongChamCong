package com.rs.doanmonhoc.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OvertimeRequestReviewRequest(
        @NotNull Boolean approved,
        @Size(max = 255) String rejectReason) {}

