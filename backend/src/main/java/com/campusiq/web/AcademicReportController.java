package com.campusiq.web;
import com.campusiq.dto.AcademicReportRow;
import com.campusiq.service.AcademicReportService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/reports") @RequiredArgsConstructor
public class AcademicReportController {
    private final AcademicReportService reports;
    @GetMapping("/academic") public List<AcademicReportRow> academic() { return reports.all(); }
}
