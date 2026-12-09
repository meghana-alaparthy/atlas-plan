package com.atlasplan.model;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tasks")
public class TaskItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long projectId;
    private String title;
    private String description;

    /** LOW, MEDIUM, HIGH, CRITICAL */
    private String priority;

    /** Estimated effort in hours. */
    private int estimateHours;

    /** Week number the work is due (1-based, relative to the plan horizon). */
    private int dueWeek;

    private String assignee;
    private String status; // TODO, IN_PROGRESS, DONE

    /** Ids of tasks that must finish before this one starts. */
    @ElementCollection(fetch = FetchType.EAGER)
    private List<Long> dependsOnIds = new ArrayList<>();

    protected TaskItem() {
    }

    public TaskItem(Long projectId, String title, String description, String priority,
                    int estimateHours, int dueWeek, String assignee, String status) {
        this.projectId = projectId;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.estimateHours = estimateHours;
        this.dueWeek = dueWeek;
        this.assignee = assignee;
        this.status = status;
    }

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public int getEstimateHours() { return estimateHours; }
    public void setEstimateHours(int estimateHours) { this.estimateHours = estimateHours; }
    public int getDueWeek() { return dueWeek; }
    public void setDueWeek(int dueWeek) { this.dueWeek = dueWeek; }
    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<Long> getDependsOnIds() { return dependsOnIds; }
    public void setDependsOnIds(List<Long> dependsOnIds) { this.dependsOnIds = dependsOnIds; }
}
