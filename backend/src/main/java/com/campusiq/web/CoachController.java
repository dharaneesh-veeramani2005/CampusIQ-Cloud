package com.campusiq.web;

import com.campusiq.dto.CoachViews.*;
import com.campusiq.service.CoachService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/ai/coach") @RequiredArgsConstructor
public class CoachController {
    private final CoachService coach;
    @GetMapping("/{enrollmentId}") public Report report(@PathVariable long enrollmentId) {
        return coach.report(enrollmentId);
    }
    @PostMapping("/{enrollmentId}/simulate") public Simulation simulate(
        @PathVariable long enrollmentId,@Valid @RequestBody Scenario scenario) {
        return coach.simulate(enrollmentId,scenario);
    }
}
