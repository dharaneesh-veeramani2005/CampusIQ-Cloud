package com.campusiq.web;
import com.campusiq.dto.Views;
import com.campusiq.service.InsightService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/insights") @RequiredArgsConstructor
public class InsightController {
    private final InsightService insights;
    @GetMapping public List<Views.Insight> all() { return insights.all(); }
    @GetMapping("/{enrollmentId}") public Views.Insight one(@PathVariable long enrollmentId) { return insights.one(enrollmentId); }
}
