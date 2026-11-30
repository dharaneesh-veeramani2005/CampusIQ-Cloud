package com.campusiq.service;

import com.campusiq.domain.Role;
import com.campusiq.dto.AcademicReportRow;
import com.campusiq.repository.JdbcAcademicReportRepository;
import java.time.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class AcademicReportService {
    private final JdbcAcademicReportRepository reports;
    private final AccessService access;
    public List<AcademicReportRow> all() {
        Role role;
        if(access.admin())role=Role.ADMIN;
        else if(access.role(Role.FACULTY))role=Role.FACULTY;
        else if(access.role(Role.STUDENT))role=Role.STUDENT;
        else { AccessService.denied();return List.of(); }
        return reports.findVisible(role,access.userId(),LocalDate.now(Clock.systemUTC()));
    }
}
