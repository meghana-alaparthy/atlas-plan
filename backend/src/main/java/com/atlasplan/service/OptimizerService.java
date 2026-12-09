package com.atlasplan.service;

import com.atlasplan.dto.Conflict;
import com.atlasplan.dto.PlanProposal;
import com.atlasplan.dto.ScheduledTask;
import com.atlasplan.dto.Suggestion;
import com.atlasplan.model.TaskItem;
import com.atlasplan.model.TeamMember;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Greedy schedule optimizer.
 *
 * <p>How it works: tasks are ordered by dependency first (a task never runs
 * before the things it depends on) and by priority within that order, then
 * each task is placed in the earliest week where its assignee still has
 * free capacity. A task that cannot fit before its due week, has no
 * assignee, or whose dependencies are missing or cyclic is reported as a
 * conflict instead of silently dropped.</p>
 */
@Service
public class OptimizerService {

    private static final Map<String, Integer> PRIORITY_RANK = Map.of(
            "CRITICAL", 0,
            "HIGH", 1,
            "MEDIUM", 2,
            "LOW", 3);

    private static final int DEFAULT_CAPACITY_HOURS = 32;

    public PlanProposal optimize(Long projectId, List<TaskItem> tasks, List<TeamMember> members) {
        int horizon = tasks.stream().mapToInt(TaskItem::getDueWeek).max().orElse(4) + 2;

        Map<String, Integer> capacity = new HashMap<>();
        for (TeamMember member : members) {
            capacity.put(member.getName(), member.getWeeklyCapacityHours());
        }

        List<TaskItem> ordered = orderTasks(tasks);
        Map<String, Map<Integer, Integer>> used = new HashMap<>(); // assignee -> week -> hours used
        Map<Long, Integer> finishWeek = new HashMap<>();           // task id -> week it finishes
        List<ScheduledTask> schedule = new ArrayList<>();
        List<Conflict> conflicts = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();
        for (TaskItem task : tasks) {
            seenIds.add(task.getId());
        }

        for (TaskItem task : ordered) {
            if ("DONE".equalsIgnoreCase(task.getStatus())) {
                finishWeek.put(task.getId(), 0);
                schedule.add(new ScheduledTask(task.getId(), task.getTitle(), task.getAssignee(),
                        0, 0, task.getEstimateHours(), task.getPriority(), task.getStatus()));
                continue;
            }

            // Dependencies: earliest start is the week after the latest dependency finishes.
            int earliestStart = 1;
            boolean blocked = false;
            for (Long depId : task.getDependsOnIds()) {
                if (!seenIds.contains(depId)) {
                    conflicts.add(Conflict.dependency(task.getId(), task.getTitle(),
                            "Depends on task " + depId + ", which is not part of this plan."));
                    blocked = true;
                } else if (finishWeek.containsKey(depId)) {
                    earliestStart = Math.max(earliestStart, finishWeek.get(depId) + 1);
                }
            }
            if (blocked) {
                continue;
            }

            String assignee = task.getAssignee();
            if (assignee == null || assignee.isBlank()) {
                conflicts.add(Conflict.unassigned(task.getId(), task.getTitle(),
                        "No assignee set, so the optimizer cannot place it."));
                continue;
            }

            int weeklyCapacity = capacity.getOrDefault(assignee, DEFAULT_CAPACITY_HOURS);
            int weeksNeeded = Math.max(1, (int) Math.ceil((double) task.getEstimateHours() / weeklyCapacity));
            int start = findEarliestFit(used, assignee, earliestStart, horizon, weeksNeeded, task.getEstimateHours(), weeklyCapacity);
            if (start < 0) {
                conflicts.add(Conflict.overCapacity(task.getId(), task.getTitle(),
                        assignee + " has no free capacity for " + task.getEstimateHours()
                                + "h within the " + horizon + "-week horizon."));
                continue;
            }

            int end = start + weeksNeeded - 1;
            book(used, assignee, start, weeksNeeded, task.getEstimateHours(), weeklyCapacity);
            finishWeek.put(task.getId(), end);
            schedule.add(new ScheduledTask(task.getId(), task.getTitle(), assignee,
                    start, end, task.getEstimateHours(), task.getPriority(), task.getStatus()));

            if (end > task.getDueWeek()) {
                conflicts.add(Conflict.missedDeadline(task.getId(), task.getTitle(),
                        "Finishes week " + end + " but is due week " + task.getDueWeek() + "."));
            }
        }

        // Tasks left unordered by the dependency sort are part of a cycle.
        Set<Long> scheduled = new HashSet<>();
        for (ScheduledTask s : schedule) {
            scheduled.add(s.taskId());
        }
        for (TaskItem task : tasks) {
            if (!scheduled.contains(task.getId()) && !"DONE".equalsIgnoreCase(task.getStatus())
                    && conflicts.stream().noneMatch(c -> c.taskId().equals(task.getId()))) {
                conflicts.add(Conflict.dependency(task.getId(), task.getTitle(),
                        "Part of a dependency cycle, so no valid order exists."));
            }
        }

        List<Suggestion> suggestions = new SuggestionService().suggest(tasks, members, conflicts, schedule);
        return new PlanProposal(projectId, horizon, schedule, conflicts, suggestions);
    }

    /**
     * Topological order (Kahn's algorithm) with priority as the tiebreak,
     * so the most important ready task is scheduled first. Tasks in a cycle
     * never become ready and are left out for the caller to flag.
     */
    List<TaskItem> orderTasks(List<TaskItem> tasks) {
        Map<Long, TaskItem> byId = new LinkedHashMap<>();
        for (TaskItem task : tasks) {
            byId.put(task.getId(), task);
        }
        Map<Long, Integer> inDegree = new HashMap<>();
        Map<Long, List<Long>> dependents = new HashMap<>();
        for (TaskItem task : tasks) {
            int deps = 0;
            for (Long depId : task.getDependsOnIds()) {
                if (byId.containsKey(depId)) {
                    deps++;
                    dependents.computeIfAbsent(depId, k -> new ArrayList<>()).add(task.getId());
                }
            }
            inDegree.put(task.getId(), deps);
        }

        List<TaskItem> ordered = new ArrayList<>();
        List<TaskItem> ready = new ArrayList<>();
        for (TaskItem task : tasks) {
            if (inDegree.get(task.getId()) == 0) {
                ready.add(task);
            }
        }
        Comparator<TaskItem> byPriority = Comparator
                .comparingInt((TaskItem t) -> PRIORITY_RANK.getOrDefault(t.getPriority(), 2))
                .thenComparingInt(TaskItem::getDueWeek);

        while (!ready.isEmpty()) {
            ready.sort(byPriority);
            TaskItem next = ready.remove(0);
            ordered.add(next);
            for (Long dependentId : dependents.getOrDefault(next.getId(), List.of())) {
                int remaining = inDegree.get(dependentId) - 1;
                inDegree.put(dependentId, remaining);
                if (remaining == 0) {
                    ready.add(byId.get(dependentId));
                }
            }
        }
        return ordered;
    }

    private int findEarliestFit(Map<String, Map<Integer, Integer>> used, String assignee,
                                int earliestStart, int horizon, int weeksNeeded,
                                int estimateHours, int weeklyCapacity) {
        int perWeek = (int) Math.ceil((double) estimateHours / weeksNeeded);
        for (int start = earliestStart; start + weeksNeeded - 1 <= horizon; start++) {
            boolean fits = true;
            for (int w = start; w < start + weeksNeeded; w++) {
                int alreadyUsed = used.getOrDefault(assignee, Map.of()).getOrDefault(w, 0);
                if (alreadyUsed + perWeek > weeklyCapacity) {
                    fits = false;
                    break;
                }
            }
            if (fits) {
                return start;
            }
        }
        return -1;
    }

    private void book(Map<String, Map<Integer, Integer>> used, String assignee,
                      int start, int weeksNeeded, int estimateHours, int weeklyCapacity) {
        int perWeek = (int) Math.ceil((double) estimateHours / weeksNeeded);
        Map<Integer, Integer> weeks = used.computeIfAbsent(assignee, k -> new HashMap<>());
        for (int w = start; w < start + weeksNeeded; w++) {
            weeks.merge(w, perWeek, Integer::sum);
        }
    }
}
