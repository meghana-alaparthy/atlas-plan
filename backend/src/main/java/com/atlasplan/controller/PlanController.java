package com.atlasplan.controller;

import com.atlasplan.dto.PlanProposal;
import com.atlasplan.events.EventBus;
import com.atlasplan.events.PlanEvent;
import com.atlasplan.model.Project;
import com.atlasplan.model.TaskItem;
import com.atlasplan.repository.ProjectRepository;
import com.atlasplan.service.PlanningService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PlanController {

    private final ProjectRepository projects;
    private final PlanningService planning;
    private final EventBus eventBus;

    public PlanController(ProjectRepository projects, PlanningService planning, EventBus eventBus) {
        this.projects = projects;
        this.planning = planning;
        this.eventBus = eventBus;
    }

    @GetMapping("/projects")
    public List<Project> listProjects() {
        return projects.findAll();
    }

    @GetMapping("/projects/{id}/tasks")
    public List<TaskItem> listTasks(@PathVariable Long id) {
        return planning.tasksForProject(id);
    }

    @GetMapping("/projects/{id}/plan")
    public PlanProposal getPlan(@PathVariable Long id) {
        return planning.buildPlan(id);
    }

    @PutMapping("/tasks/{id}")
    public ResponseEntity<TaskItem> updateTask(@PathVariable Long id, @RequestBody TaskItem changes) {
        return ResponseEntity.ok(planning.updateTask(id, changes));
    }

    /** Recent plan events, newest first — the activity feed for the dashboard. */
    @GetMapping("/events")
    public List<PlanEvent> recentEvents() {
        return eventBus.recentEvents();
    }

    /** Unknown project or task ids are a 404, not a 500. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleNotFound(IllegalArgumentException ex) {
        return ResponseEntity.status(404).body(ex.getMessage());
    }
}
