package com.atlasplan.service;

import com.atlasplan.dto.PlanProposal;
import com.atlasplan.dto.ScheduledTask;
import com.atlasplan.model.TaskItem;
import com.atlasplan.model.TeamMember;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OptimizerServiceTest {

    private final OptimizerService optimizer = new OptimizerService();

    private static TaskItem task(long id, String title, String priority, int hours, int dueWeek, String assignee) {
        TaskItem task = new TaskItem(1L, title, "", priority, hours, dueWeek, assignee, "TODO");
        setId(task, id);
        return task;
    }

    private static void setId(TaskItem task, long id) {
        try {
            var field = TaskItem.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(task, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void respectsDependencies() {
        TaskItem first = task(1, "API", "HIGH", 8, 2, "Ava Chen");
        TaskItem second = task(2, "UI", "HIGH", 8, 3, "Priya Nair");
        second.setDependsOnIds(List.of(1L));

        PlanProposal plan = optimizer.optimize(1L, List.of(second, first),
                List.of(new TeamMember("Ava Chen", "Platform", "Backend Engineer", 32),
                        new TeamMember("Priya Nair", "Web", "Frontend Engineer", 32)));

        Map<Long, ScheduledTask> byId = plan.schedule().stream()
                .collect(Collectors.toMap(ScheduledTask::taskId, s -> s));
        assertTrue(byId.get(2L).startWeek() > byId.get(1L).endWeek(),
                "dependent task must start after its dependency finishes");
        assertTrue(plan.conflicts().isEmpty(), "no conflicts expected: " + plan.conflicts());
    }

    @Test
    void higherPriorityGoesFirstWhenCapacityIsTight() {
        TeamMember ava = new TeamMember("Ava Chen", "Platform", "Backend Engineer", 8);
        TaskItem low = task(1, "Low priority chore", "LOW", 8, 1, "Ava Chen");
        TaskItem critical = task(2, "Critical fix", "CRITICAL", 8, 1, "Ava Chen");

        PlanProposal plan = optimizer.optimize(1L, List.of(low, critical), List.of(ava));

        Map<Long, ScheduledTask> byId = plan.schedule().stream()
                .collect(Collectors.toMap(ScheduledTask::taskId, s -> s));
        assertEquals(1, byId.get(2L).startWeek(), "critical task takes the only week-1 slot");
        assertEquals(2, byId.get(1L).startWeek(), "low priority task moves to week 2");
    }

    @Test
    void flagsUnassignedTasksAsConflicts() {
        TaskItem orphan = task(1, "Nobody owns this", "HIGH", 8, 2, null);

        PlanProposal plan = optimizer.optimize(1L, List.of(orphan),
                List.of(new TeamMember("Ava Chen", "Platform", "Backend Engineer", 32)));

        assertEquals(1, plan.conflicts().size());
        assertEquals("UNASSIGNED", plan.conflicts().get(0).kind());
        assertTrue(plan.suggestions().stream().anyMatch(s -> s.taskTitle().equals("Nobody owns this")),
                "an unassigned task should get a suggestion");
    }

    @Test
    void flagsDependencyCycles() {
        TaskItem a = task(1, "A", "HIGH", 8, 2, "Ava Chen");
        TaskItem b = task(2, "B", "HIGH", 8, 2, "Ava Chen");
        a.setDependsOnIds(List.of(2L));
        b.setDependsOnIds(List.of(1L));

        PlanProposal plan = optimizer.optimize(1L, List.of(a, b),
                List.of(new TeamMember("Ava Chen", "Platform", "Backend Engineer", 32)));

        assertEquals(2, plan.conflicts().size(), "both tasks in a cycle are conflicts");
        assertTrue(plan.conflicts().stream().allMatch(c -> c.kind().equals("DEPENDENCY")));
    }

    @Test
    void doneTasksDoNotConsumeCapacity() {
        TeamMember ava = new TeamMember("Ava Chen", "Platform", "Backend Engineer", 8);
        TaskItem done = task(1, "Already done", "HIGH", 8, 1, "Ava Chen");
        done.setStatus("DONE");
        TaskItem next = task(2, "Next up", "HIGH", 8, 1, "Ava Chen");

        PlanProposal plan = optimizer.optimize(1L, List.of(done, next), List.of(ava));

        Map<Long, ScheduledTask> byId = plan.schedule().stream()
                .collect(Collectors.toMap(ScheduledTask::taskId, s -> s));
        assertEquals(1, byId.get(2L).startWeek(), "done work frees the week-1 slot");
        assertTrue(plan.conflicts().isEmpty());
    }

    @Test
    void flagsMissedDeadlines() {
        TeamMember ava = new TeamMember("Ava Chen", "Platform", "Backend Engineer", 8);
        TaskItem big = task(1, "Big job", "HIGH", 24, 1, "Ava Chen");

        PlanProposal plan = optimizer.optimize(1L, List.of(big), List.of(ava));

        assertTrue(plan.conflicts().stream().anyMatch(c -> c.kind().equals("MISSED_DEADLINE")),
                "a 24h job at 8h/week cannot finish by week 1");
    }
}
