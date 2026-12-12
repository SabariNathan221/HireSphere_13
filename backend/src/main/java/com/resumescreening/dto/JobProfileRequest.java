package com.resumescreening.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record JobProfileRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 120, message = "Title must be at most 120 characters")
        String title,

        @Size(max = 8000, message = "Description must be at most 8000 characters")
        String description,

        @NotNull(message = "Minimum CGPA is required")
        @DecimalMin(value = "0.0", message = "Minimum CGPA must be between 0 and 10")
        @DecimalMax(value = "10.0", message = "Minimum CGPA must be between 0 and 10")
        BigDecimal minCgpa,

        @Size(max = 50, message = "At most 50 required skills")
        List<String> requiredSkills,

        @Size(max = 50, message = "At most 50 preferred skills")
        List<String> preferredSkills,

        com.resumescreening.core.Model.Requirements requirements,

        Boolean open) {
}
