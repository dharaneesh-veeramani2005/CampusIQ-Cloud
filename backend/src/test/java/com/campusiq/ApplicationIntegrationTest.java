package com.campusiq;

import com.campusiq.domain.*;
import com.campusiq.repository.*;
import com.fasterxml.jackson.databind.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("demo") @Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApplicationIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired EnrollmentRepository enrollments;
    @Autowired AssignmentRepository assignments;
    @Autowired SubmissionRepository submissions;
    @Autowired ClassSessionRepository sessions;
    @Autowired AttendanceRepository attendance;
    @Autowired JwtEncoder encoder;
    final Map<String,String> tokens=new HashMap<>();
    @BeforeAll void signIn() throws Exception {
        for(String role:List.of("admin","faculty","faculty2","student","student2"))tokens.put(role,login(role+"@campusiq.local","CampusDemo!2026"));
    }
    String login(String email,String password) throws Exception {
        var result=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("email",email,"password",password))))
            .andExpect(status().isOk()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }
    String bearer(String role){return "Bearer "+tokens.get(role);}
    ResultActions getAs(String path,String role) throws Exception {return mvc.perform(get(path).header("Authorization",bearer(role)));}
    ResultActions postAs(String path,String role,Object body) throws Exception {return mvc.perform(post(path).header("Authorization",bearer(role)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));}
    ResultActions putAs(String path,String role,Object body) throws Exception {return mvc.perform(put(path).header("Authorization",bearer(role)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));}
    JsonNode read(ResultActions result) throws Exception {return json.readTree(result.andReturn().getResponse().getContentAsString());}
    Enrollment enrollment(String email,long offering) {return enrollments.findByOfferingIdAndStudentUserId(offering,users.findByEmail(email).orElseThrow().getId()).orElseThrow();}

    @Test void coachEnforcesOwnershipForReportsAndSimulations() throws Exception {
        long own=enrollment("student@campusiq.local",1).getId(),peer=enrollment("student2@campusiq.local",1).getId();
        var scenario=Map.of("attendancePercent",90,"academicPercent",85,"submissionRate",1);
        mvc.perform(get("/api/ai/coach/"+own)).andExpect(status().isUnauthorized());
        getAs("/api/ai/coach/"+own,"student").andExpect(status().isOk()).andExpect(jsonPath("$.modelType").value("Logistic regression"));
        getAs("/api/ai/coach/"+peer,"student").andExpect(status().isForbidden());
        getAs("/api/ai/coach/"+own,"faculty2").andExpect(status().isForbidden());
        postAs("/api/ai/coach/"+peer+"/simulate","student",scenario).andExpect(status().isForbidden());
        postAs("/api/ai/coach/"+own+"/simulate","faculty2",scenario).andExpect(status().isForbidden());
        getAs("/api/ai/coach/"+own,"admin").andExpect(status().isOk());
    }
    @Test void coachSimulatesWithoutChangingAcademicRecordsAndValidatesInputs() throws Exception {
        long own=enrollment("student@campusiq.local",1).getId();
        String path="/api/ai/coach/"+own;
        var before=read(getAs("/api/insights/"+own,"student"));
        var report=read(getAs(path,"student").andExpect(jsonPath("$.sensitivities.length()").value(3)));
        var result=read(postAs(path+"/simulate","student",Map.of("attendancePercent",95,"academicPercent",95,"submissionRate",1))
            .andExpect(status().isOk()).andExpect(jsonPath("$.projected.provenance").value("SYNTHETIC_DEMO")));
        assertTrue(result.get("probabilityChangePoints").asDouble()<0);
        assertEquals(100*(result.at("/projected/failureProbability").asDouble()-before.at("/prediction/failureProbability").asDouble()),result.get("probabilityChangePoints").asDouble(),1e-9);
        for(var sensitivity:report.get("sensitivities"))assertTrue(sensitivity.get("probabilityChangePoints").asDouble()<=0);
        assertEquals(before,read(getAs("/api/insights/"+own,"student")));
        for(var scenario:List.of(Map.of("attendancePercent",101,"academicPercent",80,"submissionRate",1),
            Map.of("attendancePercent",80,"academicPercent",-1,"submissionRate",1),
            Map.of("attendancePercent",80,"academicPercent",80,"submissionRate",2),Map.of("academicPercent",80,"submissionRate",1)))
            postAs(path+"/simulate","student",scenario).andExpect(status().isBadRequest());
        postAs(path+"/simulate","student",Map.of("attendancePercent",0,"academicPercent",0,"submissionRate",0)).andExpect(status().isOk());
    }
    @Test void coachKeepsMissingBaselineSeparateFromHypotheticalResult() throws Exception {
        long own=enrollment("student@campusiq.local",2).getId();
        getAs("/api/ai/coach/"+own,"student").andExpect(jsonPath("$.current.prediction.available").value(false)).andExpect(jsonPath("$.sensitivities.length()").value(0));
        postAs("/api/ai/coach/"+own+"/simulate","student",Map.of("attendancePercent",90,"academicPercent",80,"submissionRate",1))
            .andExpect(status().isOk()).andExpect(jsonPath("$.projected.available").value(true)).andExpect(jsonPath("$.probabilityChangePoints").isEmpty());
    }

    @Test void publicHealthAndFrontendButProtectedAcademicData() throws Exception {
        mvc.perform(get("/coach.js")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(header().string("X-Content-Type-Options","nosniff"));
        mvc.perform(get("/api/offerings")).andExpect(status().isUnauthorized());
    }
    @Test void invalidLoginDoesNotRevealAccountExistence() throws Exception {
        for(String email:List.of("admin@campusiq.local","missing@campusiq.local"))mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email",email,"password","wrong")))).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value("Invalid email or password."));
    }
    @Test void roleBoundariesAndPrivateRosters() throws Exception {
        getAs("/api/admin/users","student").andExpect(status().isForbidden());
        getAs("/api/admin/users","faculty").andExpect(status().isForbidden());
        getAs("/api/admin/users","admin").andExpect(status().isOk()).andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
        getAs("/api/offerings","student").andExpect(jsonPath("$.length()").value(2));
        getAs("/api/offerings/1/enrollments","student").andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].student").value("Dharan"));
        getAs("/api/offerings/1/enrollments","faculty2").andExpect(status().isForbidden());
    }
    @Test void studentCannotReadPeerAcademicRecordOrPrediction() throws Exception {
        var peer=enrollment("student2@campusiq.local",1);
        getAs("/api/enrollments/"+peer.getId()+"/academic","student").andExpect(status().isForbidden());
        getAs("/api/insights/"+peer.getId(),"student").andExpect(status().isForbidden());
        getAs("/api/insights","student").andExpect(jsonPath("$.length()").value(2));
    }
    @Test void teacherCannotReadOrChangeAnotherTeachersClass() throws Exception {
        getAs("/api/offerings/3/assignments","faculty").andExpect(status().isForbidden());
        postAs("/api/offerings/3/sessions","faculty",Map.of("sessionDate",LocalDate.now().toString(),"period",2)).andExpect(status().isForbidden());
    }
    @Test void createUsersIsAtomicAndRejectsPrivilegeEscalation() throws Exception {
        var body=new HashMap<String,Object>(Map.of("name","New Student","email","new@campus.test","password","StrongPassword2026!","role","STUDENT","departmentId",1,"identifier","CSE-NEW"));
        postAs("/api/admin/users","admin",body).andExpect(status().isCreated()).andExpect(jsonPath("$.passwordHash").doesNotExist());
        body.put("email","evil@campus.test");body.put("role","ADMIN");
        postAs("/api/admin/users","admin",body).andExpect(status().isBadRequest());
        assertFalse(users.findByEmail("evil@campus.test").isPresent());
        body.put("email","new@campus.test");body.put("role","STUDENT");
        postAs("/api/admin/users","admin",body).andExpect(status().isConflict());
    }
    @Test void validatesRequestsAndUnknownFields() throws Exception {
        postAs("/api/admin/departments","admin",Map.of("code","bad lowercase","name","")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").exists());
        postAs("/api/admin/departments","admin",Map.of("code","AI","name","AI","extra",1)).andExpect(status().isBadRequest());
        getAs("/api/admin/users?size=10000","admin").andExpect(status().isBadRequest());
        getAs("/api/enrollments/not-a-number/academic","admin").andExpect(status().isBadRequest());
    }
    @Test void departmentalCrudAndForeignKeysProtectHistory() throws Exception {
        var d=read(postAs("/api/admin/departments","admin",Map.of("code","ECE","name","Electronics")).andExpect(status().isCreated()));
        putAs("/api/admin/departments/"+d.get("id").asLong(),"admin",Map.of("code","ECE","name","Electronics and Communication")).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/departments/"+d.get("id").asLong()).header("Authorization",bearer("admin"))).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/departments/1").header("Authorization",bearer("admin"))).andExpect(status().isConflict());
    }
    @Test void createsCourseOfferingAndEnrollmentWithoutDuplicates() throws Exception {
        var c=read(postAs("/api/admin/courses","admin",Map.of("code","CS400","name","Distributed Systems","credits",4,"departmentId",1)).andExpect(status().isCreated()));
        var o=read(postAs("/api/admin/offerings","admin",Map.of("courseId",c.get("id").asLong(),"facultyId",1,"term","2027","section","B")).andExpect(status().isCreated()));
        postAs("/api/admin/offerings/"+o.get("id").asLong()+"/enrollments","admin",Map.of("studentId",1)).andExpect(status().isCreated());
        postAs("/api/admin/offerings/"+o.get("id").asLong()+"/enrollments","admin",Map.of("studentId",1)).andExpect(status().isConflict());
    }
    @Test void attendanceUpsertIsAtomicAndRejectsCrossClassEnrollment() throws Exception {
        var session=read(postAs("/api/offerings/1/sessions","faculty",Map.of("sessionDate",LocalDate.now().toString(),"period",2)).andExpect(status().isCreated()));
        long sid=session.get("id").asLong(); long eid=enrollment("student@campusiq.local",1).getId();
        var body=Map.of("marks",List.of(Map.of("enrollmentId",eid,"status","PRESENT")));
        putAs("/api/sessions/"+sid+"/attendance","faculty",body).andExpect(status().isNoContent());
        putAs("/api/sessions/"+sid+"/attendance","faculty",body).andExpect(status().isNoContent());
        assertEquals(1,attendance.findBySessionId(sid).size());
        long wrong=enrollment("student@campusiq.local",2).getId();
        putAs("/api/sessions/"+sid+"/attendance","faculty",Map.of("marks",List.of(Map.of("enrollmentId",eid,"status","ABSENT"),Map.of("enrollmentId",wrong,"status","PRESENT")))).andExpect(status().isBadRequest());
        // The enclosing test transaction joins service transactions; rollback atomicity is tested separately by HTTP smoke.
        putAs("/api/sessions/"+sid+"/attendance","student",body).andExpect(status().isForbidden());
    }
    @Test void preventsDuplicateSessionsAndFutureAttendance() throws Exception {
        var body=Map.of("sessionDate",LocalDate.now().toString(),"period",3);
        postAs("/api/offerings/1/sessions","faculty",body).andExpect(status().isCreated());
        postAs("/api/offerings/1/sessions","faculty",body).andExpect(status().isConflict());
        postAs("/api/offerings/1/sessions","faculty",Map.of("sessionDate",LocalDate.now().plusDays(1).toString(),"period",1)).andExpect(status().isBadRequest());
    }
    @Test void studentsCannotWriteAcademicRecords() throws Exception {
        long eid=enrollment("student@campusiq.local",1).getId();
        putAs("/api/enrollments/"+eid+"/records","student",Map.of("assessment","Exam","score",90,"maxScore",100)).andExpect(status().isForbidden());
        putAs("/api/enrollments/"+eid+"/records","faculty",Map.of("assessment","Exam","score",101,"maxScore",100)).andExpect(status().isBadRequest());
        putAs("/api/enrollments/"+eid+"/records","faculty",Map.of("assessment","Exam","score",90,"maxScore",100)).andExpect(status().isOk());
        putAs("/api/enrollments/"+eid+"/records","faculty",Map.of("assessment","Exam","score",95,"maxScore",100)).andExpect(status().isOk());
        getAs("/api/enrollments/"+eid+"/academic","student").andExpect(jsonPath("$.records.length()").value(3));
    }
    @Test void assignmentLifecycleAndGradeLimits() throws Exception {
        var a=read(postAs("/api/offerings/1/assignments","faculty",Map.of("title","Test task","description","Answer this task","dueDate",LocalDate.now().plusDays(2).toString(),"maxScore",50)).andExpect(status().isCreated()));
        long aid=a.get("id").asLong();
        var sub=read(putAs("/api/assignments/"+aid+"/submission","student",Map.of("content","My answer")).andExpect(status().isOk()));
        getAs("/api/assignments/"+aid+"/submissions","student2").andExpect(jsonPath("$.length()").value(0));
        long sid=sub.get("id").asLong();
        putAs("/api/submissions/"+sid+"/grade","faculty2",Map.of("score",40,"feedback","Good","version",0)).andExpect(status().isForbidden());
        putAs("/api/submissions/"+sid+"/grade","faculty",Map.of("score",51,"feedback","Good","version",0)).andExpect(status().isBadRequest());
        putAs("/api/submissions/"+sid+"/grade","faculty",Map.of("score",40,"feedback","Good","version",0)).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        putAs("/api/submissions/"+sid+"/grade","faculty",Map.of("score",41,"feedback","Changed","version",0)).andExpect(status().isConflict());
        putAs("/api/assignments/"+aid+"/submission","student",Map.of("content","Changed")).andExpect(status().isBadRequest());
        putAs("/api/offerings/1/assignments/"+aid,"faculty",Map.of("title","Test","description","Updated","dueDate",LocalDate.now().plusDays(3).toString(),"maxScore",20)).andExpect(status().isBadRequest());
    }
    @Test void overdueAssignmentsRejectSubmission() throws Exception {
        long aid=assignments.findByOfferingIdOrderByDueDateDesc(1L).stream().filter(a->a.getDueDate().isBefore(LocalDate.now())).findFirst().orElseThrow().getId();
        putAs("/api/assignments/"+aid+"/submission","student2",Map.of("content","Late work")).andExpect(status().isBadRequest());
    }
    @Test void attendanceFormulaAndModelProvenanceAreExplicit() throws Exception {
        long eid=enrollment("student@campusiq.local",1).getId();
        getAs("/api/insights/"+eid,"student").andExpect(jsonPath("$.attendancePercent").value(75.0))
            .andExpect(jsonPath("$.academicPercent").value(82.0)).andExpect(jsonPath("$.attendanceRisk").value("ON_TRACK"))
            .andExpect(jsonPath("$.prediction.provenance").value("SYNTHETIC_DEMO")).andExpect(jsonPath("$.prediction.available").value(true));
        long empty=enrollment("student@campusiq.local",2).getId();
        getAs("/api/insights/"+empty,"student").andExpect(jsonPath("$.attendanceRisk").value("NO_DATA")).andExpect(jsonPath("$.prediction.available").value(false));
    }
    @Test void excusedAttendanceDoesNotInflateOrReduceRate() throws Exception {
        long eid=enrollment("student@campusiq.local",1).getId();
        var s=read(postAs("/api/offerings/1/sessions","faculty",Map.of("sessionDate",LocalDate.now().toString(),"period",4)));
        putAs("/api/sessions/"+s.get("id").asLong()+"/attendance","faculty",Map.of("marks",List.of(Map.of("enrollmentId",eid,"status","EXCUSED")))).andExpect(status().isNoContent());
        getAs("/api/insights/"+eid,"student").andExpect(jsonPath("$.attendancePercent").value(75.0)).andExpect(jsonPath("$.excused").value(1));
    }
    @Test void disabledAccountAndLogoutInvalidateExistingTokens() throws Exception {
        var u=users.findByEmail("student@campusiq.local").orElseThrow();
        putAs("/api/admin/users/"+u.getId(),"admin",Map.of("name",u.getName(),"active",false,"version",u.getVersion())).andExpect(status().isOk());
        getAs("/api/auth/me","student").andExpect(status().isUnauthorized());
        postAs("/api/auth/logout","student2",Map.of()).andExpect(status().isNoContent());
        getAs("/api/auth/me","student2").andExpect(status().isUnauthorized());
    }
    @Test void passwordChangeRevokesTokenAndHashesNewPassword() throws Exception {
        putAs("/api/auth/password","student",Map.of("currentPassword","CampusDemo!2026","newPassword","NewStrongPassword2026!")).andExpect(status().isNoContent());
        getAs("/api/auth/me","student").andExpect(status().isUnauthorized());
        String fresh=login("student@campusiq.local","NewStrongPassword2026!");
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+fresh)).andExpect(status().isOk());
        assertNotEquals("NewStrongPassword2026!",users.findByEmail("student@campusiq.local").orElseThrow().getPasswordHash());
    }
    @Test void expiredForgedAndWrongAudienceTokensAreRejected() throws Exception {
        var u=users.findByEmail("student@campusiq.local").orElseThrow();
        for (boolean expired:List.of(true,false)) {
            var claims=JwtClaimsSet.builder().issuer("campusiq").subject(u.getId().toString()).audience(List.of(expired?"campusiq-web":"other"))
                .issuedAt(Instant.now().minusSeconds(7200)).expiresAt(expired?Instant.now().minusSeconds(3600):Instant.now().plusSeconds(1200)).claim("role","STUDENT").claim("ver",0).build();
            var token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
            mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+token)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/api/auth/me").header("Authorization",bearer("student")+"tampered")).andExpect(status().isUnauthorized());
    }
    @Test void preventsDisablingAdminAndRejectsStaleAccountUpdates() throws Exception {
        var u=users.findByEmail("admin@campusiq.local").orElseThrow();
        putAs("/api/admin/users/"+u.getId(),"admin",Map.of("name",u.getName(),"active",false,"version",u.getVersion())).andExpect(status().isBadRequest());
        putAs("/api/admin/users/"+u.getId(),"admin",Map.of("name",u.getName(),"active",true,"version",999)).andExpect(status().isConflict());
    }
    @Test void personalTasksStayPrivateAndRejectStaleEdits() throws Exception {
        var task=read(postAs("/api/workspace/tasks","student",Map.of("title","Private revision plan","dueDate",LocalDate.now().toString(),"priority","HIGH","completed",false)).andExpect(status().isCreated()));
        long id=task.get("id").asLong();
        var update=new HashMap<String,Object>(Map.of("title","Private revision plan","dueDate",LocalDate.now().toString(),"priority","HIGH","completed",true,"version",task.get("version").asLong()));
        putAs("/api/workspace/tasks/"+id,"student2",update).andExpect(status().isNotFound());
        putAs("/api/workspace/tasks/"+id,"admin",update).andExpect(status().isNotFound());
        assertFalse(read(getAs("/api/workspace/tasks","student2")).toString().contains("Private revision plan"));
        putAs("/api/workspace/tasks/"+id,"student",update).andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true)).andExpect(jsonPath("$.version").value(1));
        putAs("/api/workspace/tasks/"+id,"student",update).andExpect(status().isConflict());
        mvc.perform(delete("/api/workspace/tasks/"+id).header("Authorization",bearer("faculty"))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/workspace/tasks/"+id).header("Authorization",bearer("student"))).andExpect(status().isNoContent());
    }
    @Test void taskValidationAndAnonymousAccessAreEnforced() throws Exception {
        postAs("/api/workspace/tasks","student",Map.of("title"," ","dueDate",LocalDate.now().toString(),"priority","URGENT")).andExpect(status().isBadRequest());
        postAs("/api/workspace/tasks","student",Map.of("title","Missing due date","priority","LOW")).andExpect(status().isBadRequest());
        postAs("/api/workspace/tasks","student",Map.of("title","Forged owner","dueDate",LocalDate.now().toString(),"priority","LOW","ownerId",1)).andExpect(status().isBadRequest());
        for(var path:List.of("tasks","announcements","agenda")) mvc.perform(get("/api/workspace/"+path)).andExpect(status().isUnauthorized());
        mvc.perform(get("/workspace.js")).andExpect(status().isOk());
    }
    @Test void facultyAnnouncementsRespectClassOwnershipAndCampusScope() throws Exception {
        var campus=Map.of("title","Campus news","body","An institutional update.");
        postAs("/api/workspace/announcements","faculty",campus).andExpect(status().isForbidden());
        postAs("/api/workspace/announcements","student",campus).andExpect(status().isForbidden());
        postAs("/api/workspace/announcements","faculty",Map.of("title","Wrong class","body","Not permitted","offeringId",3)).andExpect(status().isForbidden());
        var note=read(postAs("/api/workspace/announcements","faculty2",Map.of("title","Restricted cloud notice","body","For cloud faculty and enrolled students only.","offeringId",3)).andExpect(status().isCreated()));
        assertFalse(read(getAs("/api/workspace/announcements","student")).toString().contains("Restricted cloud notice"));
        assertFalse(read(getAs("/api/workspace/announcements","faculty")).toString().contains("Restricted cloud notice"));
        assertTrue(read(getAs("/api/workspace/announcements","admin")).toString().contains("Restricted cloud notice"));
        putAs("/api/workspace/announcements/"+note.get("id").asLong()+"/read","student",Map.of()).andExpect(status().isForbidden());
        putAs("/api/workspace/announcements/"+note.get("id").asLong()+"/archive","faculty",Map.of()).andExpect(status().isForbidden());
    }
    @Test void announcementReadsArePersonalAndArchivingPreservesAccessRules() throws Exception {
        var note=read(postAs("/api/workspace/announcements","faculty",Map.of("title","Class review","body","Bring your design questions.","offeringId",1)).andExpect(status().isCreated()));
        long id=note.get("id").asLong();
        putAs("/api/workspace/announcements/"+id+"/read","student",Map.of()).andExpect(status().isNoContent());
        putAs("/api/workspace/announcements/"+id+"/read","student",Map.of()).andExpect(status().isNoContent());
        var mine=read(getAs("/api/workspace/announcements","student"));
        var peer=read(getAs("/api/workspace/announcements","student2"));
        for(var n:mine)if(n.get("id").asLong()==id)assertTrue(n.get("read").asBoolean());
        for(var n:peer)if(n.get("id").asLong()==id)assertFalse(n.get("read").asBoolean());
        putAs("/api/workspace/announcements/"+id+"/archive","student",Map.of()).andExpect(status().isForbidden());
        putAs("/api/workspace/announcements/"+id+"/archive","faculty",Map.of()).andExpect(status().isNoContent());
        for(var n:read(getAs("/api/workspace/announcements","student")))assertNotEquals(id,n.get("id").asLong());
        putAs("/api/workspace/announcements/"+id+"/read","student",Map.of()).andExpect(status().isNotFound());
    }
    @Test void globalAnnouncementsAreVisibleWithoutClassEnrollment() throws Exception {
        var note=read(postAs("/api/workspace/announcements","admin",Map.of("title","Global service notice","body","For everyone.")).andExpect(status().isCreated()));
        assertTrue(note.get("offeringId").isNull());
        assertTrue(read(getAs("/api/workspace/announcements","faculty2")).toString().contains("Global service notice"));
        postAs("/api/workspace/announcements","admin",Map.of("title"," ","body","Bad title")).andExpect(status().isBadRequest());
    }
    @Test void agendaReflectsOnlyOwnSubmissionStatus() throws Exception {
        var mine=read(getAs("/api/workspace/agenda","student").andExpect(status().isOk()));
        var peer=read(getAs("/api/workspace/agenda","student2").andExpect(status().isOk()));
        assertEquals(2,mine.size());
        for(var a:mine) {
            assertEquals(1,a.get("offeringId").asLong());
            if(a.get("title").asText().equals("Object-oriented design review")) {
                assertEquals("GRADED",a.get("status").asText());assertEquals(82,a.get("score").asInt());
            }
        }
        for(var a:peer)if(a.get("title").asText().equals("Object-oriented design review")) {
            assertEquals("MISSING",a.get("status").asText());assertTrue(a.get("score").isNull());
        }
        getAs("/api/workspace/agenda","faculty2").andExpect(jsonPath("$.length()").value(0));
    }

    @Test void jdbcReportEnforcesAuthenticatedScope() throws Exception {
        mvc.perform(get("/api/reports/academic")).andExpect(status().isUnauthorized());
        getAs("/api/reports/academic","admin").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        getAs("/api/reports/academic","faculty").andExpect(jsonPath("$.length()").value(4));
        getAs("/api/reports/academic","faculty2").andExpect(jsonPath("$.length()").value(0));
        var studentRows=read(getAs("/api/reports/academic?role=ADMIN&userId=1","student").andExpect(status().isOk()));
        assertEquals(2,studentRows.size());
        for(var row:studentRows)assertEquals("Dharan",row.get("student").asText());
        for(var row:read(getAs("/api/reports/academic","student2")))assertEquals("Meera S",row.get("student").asText());
    }
    @Test void jdbcReportAggregatesWithoutJoinMultiplication() throws Exception {
        var rows=read(getAs("/api/reports/academic","student"));
        long id=enrollment("student@campusiq.local",1).getId();
        var row=java.util.stream.StreamSupport.stream(rows.spliterator(),false).filter(r->r.get("enrollmentId").asLong()==id).findFirst().orElseThrow();
        assertEquals(9,row.get("present").asInt());assertEquals(3,row.get("absent").asInt());
        assertEquals(0,row.get("excused").asInt());assertEquals(0,row.get("unmarkedSessions").asInt());
        assertEquals(75.0,row.get("attendancePercent").asDouble(),0.0001);
        assertEquals(82.0,row.get("academicPercent").asDouble(),0.0001);
        assertEquals(1.0,row.get("submissionRate").asDouble(),0.0001);
        assertEquals("ON_TRACK",row.get("attendanceRisk").asText());
    }
    @Test void jdbcReportPreservesMissingDataAndMatchesInsights() throws Exception {
        var rows=read(getAs("/api/reports/academic","admin"));
        for(var row:rows) {
            var insight=read(getAs("/api/insights/"+row.get("enrollmentId").asLong(),"admin"));
            for(var key:List.of("attendancePercent","academicPercent","submissionRate")) {
                if(insight.get(key).isNull())assertTrue(row.get(key).isNull(),key);
                else assertEquals(insight.get(key).asDouble(),row.get(key).asDouble(),0.0001,key);
            }
            assertEquals(insight.get("attendanceRisk").asText(),row.get("attendanceRisk").asText());
        }
        long emptyId=enrollment("student@campusiq.local",2).getId();
        var empty=java.util.stream.StreamSupport.stream(rows.spliterator(),false).filter(r->r.get("enrollmentId").asLong()==emptyId).findFirst().orElseThrow();
        assertTrue(empty.get("attendancePercent").isNull());
        assertTrue(empty.get("academicPercent").isNull());
        assertTrue(empty.get("submissionRate").isNull());
        assertEquals("NO_DATA",empty.get("attendanceRisk").asText());
    }

}
