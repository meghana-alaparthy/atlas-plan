package com.atlasplan.service;

import com.atlasplan.dto.PlanProposal;
import com.atlasplan.events.EventBus;
import com.atlasplan.events.PlanEvent;
import com.atlasplan.model.TaskItem;
import com.atlasplan.repository.ProjectRepository;
import com.atlasplan.repository.TaskRepository;
import com.atlasplan.repository.TeamMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlanningService {

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final TeamMemberRepository members;
    private final OptimizerService optimizer;
    private final EventBus eventBus;

    public PlanningService(ProjectRepository projects, TaskRepository tasks,
                           TeamMemberRepository members, OptimizerService optimizer,
                           EventBus eventBus) {
        this.projects = projects;
        this.tasks = tasks;
        this.members = members;
        this.optimizer = optimizer;
        this.eventBus = eventBus;
    }

    public PlanProposal buildPlan(Long projectId) {
        projects.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("No project with id " + projectId));
        PlanProposal proposal = optimizer.optimize(projectId,
                tasks.findByProjectId(projectId), members.findAll());
        eventBus.publish(EventBus.TOPIC_PLAN_UPDATES, PlanEvent.of(
                EventBus.TOPIC_PLAN_UPDATES, "PLAN_OPTIMIZED", projectId, null,
                "Plan rebuilt for project " + projectId + ": " + proposal.schedule().size()
                        + " tasks scheduled, " + proposal.conflicts().size() + " conflicts."));
        proposal.conflicts().forEach(conflict -> eventBus.publish(EventBus.TOPIC_CONFLICTS,
                PlanEvent.of(EventBus.TOPIC_CONFLICTS, "CONFLICT_" + conflict.kind(),
                        projectId, conflict.taskId(), conflict.title() + ": " + conflict.detail())));
        return proposal;
    }

    @Transactional
    public TaskItem updateTask(Long taskId, TaskItem changes) {
        TaskItem task = tasks.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("No task with id " + taskId));
        if (changes.getTitle() != null) task.setTitle(changes.getTitle());
        if (changes.getStatus() != null) task.setStatus(changes.getStatus());
        if (changes.getAssignee() != null) task.setAssignee(changes.getAssignee());
        if (changes.getPriority() != null) task.setPriority(changes.getPriority());
        if (changes.getEstimateHours() > 0) task.setEstimateHours(changes.getEstimateHours());
        if (changes.getDueWeek() > 0) task.setDueWeek(changes.getDueWeek());
        TaskItem saved = tasks.save(task);

        eventBus.publish(EventBus.TOPIC_TASK_EVENTS, PlanEvent.of(
                EventBus.TOPIC_TASK_EVENTS, "TASK_UPDATED", task.getProjectId(), task.getId(),
                "Task '" + task.getTitle() + "' updated (status=" + task.getStatus()
                        + ", assignee=" + task.getAssignee() + ")."));
        eventBus.publish(EventBus.TOPIC_PLAN_UPDATES, PlanEvent.of(
                EventBus.TOPIC_PLAN_UPDATES, "PLAN_STALE", task.getProjectId(), task.getId(),
                "Plan for project " + task.getProjectId() + " changed; re-optimize to refresh the schedule."));
        return saved;
    }

    public List<TaskItem> tasksForProject(Long projectId) {
        return tasks.findByProjectId(projectId);
    }
}
