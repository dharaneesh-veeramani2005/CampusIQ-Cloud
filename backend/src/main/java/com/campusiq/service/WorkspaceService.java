package com.campusiq.service;

import com.campusiq.domain.*;
import com.campusiq.dto.WorkspaceDtos.*;
import com.campusiq.repository.*;
import java.util.*;
import java.time.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static com.campusiq.service.AccessService.*;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class WorkspaceService {
    private final PersonalTaskRepository tasks;
    private final AnnouncementRepository announcements;
    private final AnnouncementReadRepository reads;
    private final UserRepository users;
    private final OfferingRepository offerings;
    private final AcademicService academic;
    private final AccessService access;
    private final EnrollmentRepository enrollments;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;

    public List<AgendaView> agenda() {
        var result=new ArrayList<AgendaView>();
        var today=LocalDate.now(Clock.systemUTC());
        for(var offering:academic.visibleOfferings()) {
            var submitted=new HashMap<Long,Submission>();
            if(access.role(Role.STUDENT)) {
                var e=enrollments.findByOfferingIdAndStudentUserId(offering.getId(),access.userId()).orElseThrow();
                submissions.findByEnrollmentId(e.getId()).forEach(s->submitted.put(s.getAssignment().getId(),s));
            }
            for(var a:assignments.findByOfferingIdOrderByDueDateDesc(offering.getId())) {
                var s=submitted.get(a.getId());
                String status=s!=null?(s.getScore()==null?"SUBMITTED":"GRADED"):a.getDueDate().isBefore(today)?(access.role(Role.STUDENT)?"MISSING":"CLOSED"):"OPEN";
                result.add(new AgendaView(a.getId(),offering.getId(),a.getTitle(),offering.getCourse().getCode(),a.getDueDate(),status,s==null?null:s.getScore(),a.getMaxScore()));
            }
        }
        result.sort(Comparator.comparing(AgendaView::dueDate).thenComparingLong(AgendaView::id));
        return result;
    }

    public List<TaskView> tasks() {
        return tasks.findByOwnerIdOrderByCompletedAscDueDateAscIdAsc(access.userId(),PageRequest.of(0,200)).stream().map(this::taskView).toList();
    }
    private PersonalTask ownTask(long id) {
        return tasks.findByIdAndOwnerId(id,access.userId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Task not found."));
    }
    @Transactional public TaskView saveTask(Long id, TaskWrite input) {
        PersonalTask task;
        if (id==null) {
            check(tasks.countByOwnerId(access.userId())<200,"Your planner holds 200 tasks. Remove completed tasks before adding more.");
            task=new PersonalTask(); task.setOwner(require(users,access.userId()));
        } else {
            task=ownTask(id);
            if (input.version()==null || input.version()!=task.getVersion())
                throw new ResponseStatusException(HttpStatus.CONFLICT,"This task changed. Refresh and try again.");
        }
        task.setTitle(input.title().strip());task.setDueDate(input.dueDate());task.setPriority(input.priority());task.setCompleted(input.completed());
        return taskView(tasks.saveAndFlush(task));
    }
    @Transactional public void deleteTask(long id) { tasks.delete(ownTask(id)); }
    private TaskView taskView(PersonalTask task) { return new TaskView(task.getId(),task.getTitle(),task.getDueDate(),task.getPriority(),task.isCompleted(),task.getVersion()); }

    public List<AnnouncementView> announcements() {
        var ids=new ArrayList<>(academic.visibleOfferings().stream().map(Offering::getId).toList());
        if(ids.isEmpty())ids.add(-1L);
        var visible=announcements.visible(access.admin(),ids,PageRequest.of(0,100));
        if(visible.isEmpty())return List.of();
        var readIds=new HashSet<>(reads.readIds(access.userId(),visible.stream().map(Announcement::getId).toList()));
        return visible.stream().map(a->announcementView(a,readIds.contains(a.getId()))).toList();
    }
    @Transactional public AnnouncementView publish(AnnouncementWrite input) {
        if(access.role(Role.STUDENT))denied();
        Offering offering=null;
        if(input.offeringId()==null) { if(!access.admin())denied(); }
        else { offering=require(offerings,input.offeringId());access.manage(offering); }
        var a=new Announcement();a.setAuthor(require(users,access.userId()));a.setOffering(offering);
        a.setTitle(input.title().strip());a.setBody(input.body().strip());
        return announcementView(announcements.saveAndFlush(a),false);
    }
    private Announcement visibleAnnouncement(long id) {
        var a=require(announcements,id);
        if(a.isArchived())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Announcement not found.");
        if(a.getOffering()!=null)access.view(a.getOffering());
        return a;
    }
    @Transactional public void markRead(long id) {
        var a=visibleAnnouncement(id);
        if(!reads.existsByAnnouncementIdAndReaderId(id,access.userId())) {
            var r=new AnnouncementRead();r.setAnnouncement(a);r.setReader(require(users,access.userId()));reads.save(r);
        }
    }
    @Transactional public void archive(long id) {
        var a=visibleAnnouncement(id);
        if(!access.admin() && a.getAuthor().getId()!=access.userId())denied();
        a.setArchived(true);
    }
    private AnnouncementView announcementView(Announcement a, boolean read) {
        var o=a.getOffering();
        return new AnnouncementView(a.getId(),a.getTitle(),a.getBody(),a.getAuthor().getName(),
            o==null?"Campus-wide":o.getCourse().getCode()+" · "+o.getTerm()+" · "+o.getSection(),o==null?null:o.getId(),
            a.getCreatedAt(),read,access.admin()||a.getAuthor().getId()==access.userId());
    }
}
