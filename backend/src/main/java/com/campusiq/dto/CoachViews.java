package com.campusiq.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public final class CoachViews {
    private CoachViews() {}
    public record Scenario(
        @NotNull @DecimalMin("0") @DecimalMax("100") Double attendancePercent,
        @NotNull @DecimalMin("0") @DecimalMax("100") Double academicPercent,
        @NotNull @DecimalMin("0") @DecimalMax("1") Double submissionRate) {}
    public record Sensitivity(String feature, double currentValue, double comparisonValue,
                              double probabilityChangePoints) {}
    public record Report(Views.Insight current, String modelType, List<Sensitivity> sensitivities,
                         String explanation) {}
    public record Simulation(Views.Insight current, Scenario scenario, Views.Prediction projected,
                             Double probabilityChangePoints, String explanation) {}
}
