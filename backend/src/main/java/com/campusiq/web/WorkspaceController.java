package com.campusiq.web;
import com.campusiq.dto.WorkspaceDtos.*;
import com.campusiq.service.WorkspaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/workspace") @RequiredArgsConstructor
public class WorkspaceController {
    private final WorkspaceService workspace;
    @GetMapping("/agenda") public List<AgendaView> agenda() { return workspace.agenda(); }
    @GetMapping("/tasks") public List<TaskView> tasks() { return workspace.tasks(); }
    @PostMapping("/tasks") @ResponseStatus(HttpStatus.CREATED) public TaskView create(@Valid @RequestBody TaskWrite input) { return workspace.saveTask(null,input); }
    @PutMapping("/tasks/{id}") public TaskView update(@PathVariable long id,@Valid @RequestBody TaskWrite input) { return workspace.saveTask(id,input); }
    @DeleteMapping("/tasks/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable long id) { workspace.deleteTask(id); }
    @GetMapping("/announcements") public List<AnnouncementView> announcements() { return workspace.announcements(); }
    @PostMapping("/announcements") @ResponseStatus(HttpStatus.CREATED) public AnnouncementView publish(@Valid @RequestBody AnnouncementWrite input) { return workspace.publish(input); }
    @PutMapping("/announcements/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT) public void read(@PathVariable long id) { workspace.markRead(id); }
    @PutMapping("/announcements/{id}/archive") @ResponseStatus(HttpStatus.NO_CONTENT) public void archive(@PathVariable long id) { workspace.archive(id); }
}
