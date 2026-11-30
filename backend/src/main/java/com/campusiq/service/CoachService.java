package com.campusiq.service;

import com.campusiq.dto.CoachViews.*;
import com.campusiq.dto.Views;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Advisory model exploration. Scenarios never write academic records. */
@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class CoachService {
    private final InsightService insights;
    private final PredictionService predictions;

    public Report report(long enrollmentId) {
        var current=insights.one(enrollmentId); // Reuse student/faculty ownership checks.
        var comparisons=new ArrayList<Sensitivity>();
        if (current.prediction().available()) {
            double a=current.attendancePercent(), g=current.academicPercent(), s=current.submissionRate();
            double targetAttendance=Math.max(a,90), targetGrade=Math.max(g,80), targetSubmission=1;
            comparisons.add(sensitivity("Attendance",a,targetAttendance,current,predictions.predict(targetAttendance,g,s)));
            comparisons.add(sensitivity("Assessment average",g,targetGrade,current,predictions.predict(a,targetGrade,s)));
            comparisons.add(sensitivity("Past-due submission rate",s*100,targetSubmission*100,current,predictions.predict(a,g,targetSubmission)));
        }
        return new Report(current,"Logistic regression",comparisons,
            "Each comparison changes one input while holding the others fixed. These are model sensitivities, not causes or guaranteed outcomes. Planning targets (90% attendance, 80% assessments, 100% submissions) are illustrative, not institutional requirements.");
    }

    public Simulation simulate(long enrollmentId,Scenario scenario) {
        var current=insights.one(enrollmentId);
        var projected=predictions.predict(scenario.attendancePercent(),scenario.academicPercent(),scenario.submissionRate());
        Double difference=current.prediction().available() && projected.available()
            ?100*(projected.failureProbability()-current.prediction().failureProbability()):null;
        return new Simulation(current,scenario,projected,difference,
            "Hypothetical inputs only; no attendance, grades or submissions have been changed. A lower model probability is not evidence that an intervention will work. Review any academic concerns with faculty.");
    }

    private Sensitivity sensitivity(String feature,double value,double target,Views.Insight current,Views.Prediction projected) {
        return new Sensitivity(feature,value,target,100*(projected.failureProbability()-current.prediction().failureProbability()));
    }
}
