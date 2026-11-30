package com.campusiq.service;

import com.campusiq.domain.*;
import com.campusiq.dto.Views;
import com.campusiq.repository.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.campusiq.service.AccessService.*;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class InsightService {
    private final EnrollmentRepository enrollments;
    private final AttendanceRepository attendance;
    private final AcademicRecordRepository records;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final ClassSessionRepository sessions;
    private final AcademicService academic;
    private final AccessService access;
    private final PredictionService predictions;
    public List<Views.Insight> all() {
        if (access.role(Role.STUDENT)) return enrollments.findByStudentUserId(access.userId()).stream().map(this::calculate).toList();
        return academic.visibleOfferings().stream().flatMap(o->enrollments.findByOfferingId(o.getId()).stream()).map(this::calculate).toList();
    }
    public Views.Insight one(long enrollmentId) { var e=require(enrollments,enrollmentId); access.view(e); return calculate(e); }
    private Views.Insight calculate(Enrollment e) {
        var marks=attendance.findByEnrollmentId(e.getId());
        int present=(int)marks.stream().filter(a->a.getStatus()==AttendanceStatus.PRESENT).count();
        int absent=(int)marks.stream().filter(a->a.getStatus()==AttendanceStatus.ABSENT).count();
        int excused=marks.size()-present-absent;
        Double percent=present+absent==0?null:100.0*present/(present+absent);
        var grades=records.findByEnrollmentId(e.getId());
        Double score=grades.isEmpty()?null:grades.stream().mapToDouble(r->100.0*r.getScore()/r.getMaxScore()).average().orElseThrow();
        var due=assignments.findByOfferingIdOrderByDueDateDesc(e.getOffering().getId()).stream().filter(a->a.getDueDate().isBefore(LocalDate.now(Clock.systemUTC()))).toList();
        var submitted=submissions.findByEnrollmentId(e.getId());
        long complete=due.stream().filter(a->submitted.stream().anyMatch(s->s.getAssignment().getId().equals(a.getId()))).count();
        Double rate=due.isEmpty()?null:(double)complete/due.size();
        String risk=percent==null?"NO_DATA":percent<65?"HIGH":percent<75?"WATCH":"ON_TRACK";
        var tips=new ArrayList<String>();
        if (percent==null) tips.add("Record attendance before evaluating attendance risk.");
        else if (percent<75) {
            int needed=(int)Math.ceil((.75*(present+absent)-present)/.25);
            tips.add("Attend the next "+needed+" counted sessions to reach 75%, assuming no further absences. Confirm your institution's policy.");
        } else tips.add("Maintain attendance at or above the configured 75% planning threshold.");
        if (score!=null && score<60) tips.add("Schedule a faculty review and practise topics from your lowest-scoring assessment.");
        if (rate!=null && rate<1) tips.add("Discuss "+(due.size()-complete)+" missing past-due assignment(s) with your faculty member.");
        if (score==null) tips.add("Academic recommendations need at least one recorded assessment.");
        return new Views.Insight(e.getId(),e.getStudent().getUser().getName(),e.getOffering().getCourse().getName(),marks.size(),present,absent,excused,
            Math.max(0,sessions.findByOfferingIdOrderBySessionDateDescPeriodDesc(e.getOffering().getId()).size()-marks.size()),percent,score,rate,risk,
            predictions.predict(percent,score,rate),tips);
    }
}
