package com.atlasplan.dto;

public record ScheduledTask(Long taskId, String title, String assignee, int startWeek,
                            int endWeek, int estimateHours, String priority, String status) {
}
