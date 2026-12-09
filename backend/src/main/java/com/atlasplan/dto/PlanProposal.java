package com.atlasplan.dto;

import java.util.List;

public record PlanProposal(Long projectId, int horizonWeeks, List<ScheduledTask> schedule,
                           List<Conflict> conflicts, List<Suggestion> suggestions) {
}
