package com.atlasplan.service;

import com.atlasplan.dto.Conflict;
import com.atlasplan.dto.ScheduledTask;
import com.atlasplan.dto.Suggestion;
import com.atlasplan.model.TaskItem;
import com.atlasplan.model.TeamMember;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Planning helper that scores and ranks fix-up suggestions for a plan.
 * It works entirely from the seeded plan data — priority, due weeks,
 * estimates and spare capacity — with a small weighted scoring rule, so
 * the advice is explainable and runs with no external service involved.
 */
@Service
public class SuggestionService {

    private static final Map<String, Integer> PRIORITY_WEIGHT = Map.of(
            "CRITICAL", 40,
            "HIGH", 30,
            "MEDIUM", 20,
            "LOW", 10);

    public List<Suggestion> suggest(List<TaskItem> tasks, List<TeamMember> members,
                                    List<Conflict> conflicts, List<ScheduledTask> schedule) {
        Map<String, TaskItem> byTitle = new HashMap<>();
        for (TaskItem task : tasks) {
            byTitle.put(task.getTitle(), task);
        }
        Map<Long, ScheduledTask> scheduledById = new HashMap<>();
        for (ScheduledTask s : schedule) {
            scheduledById.put(s.taskId(), s);
        }

        // Spare weekly capacity per person, from what the schedule actually booked.
        Map<String, Integer> bookedHours = new HashMap<>();
        for (ScheduledTask s : schedule) {
            if (s.startWeek() > 0) {
                bookedHours.merge(s.assignee(), s.estimateHours(), Integer::sum);
            }
        }
        Map<String, Integer> spareHours = new HashMap<>();
        for (TeamMember member : members) {
            int totalCapacity = member.getWeeklyCapacityHours() * 4; // 4-week window
            spareHours.put(member.getName(), Math.max(0, totalCapacity - bookedHours.getOrDefault(member.getName(), 0)));
        }

        List<Suggestion> suggestions = new ArrayList<>();
        for (Conflict conflict : conflicts) {
            TaskItem task = byTitle.get(conflict.title());
            if (task == null) {
                continue;
            }
            int base = PRIORITY_WEIGHT.getOrDefault(task.getPriority(), 20);

            switch (conflict.kind()) {
                case "OVER_CAPACITY", "MISSED_DEADLINE" -> {
                    String bestSpare = members.stream()
                            .filter(m -> !m.getName().equals(task.getAssignee()))
                            .filter(m -> spareHours.getOrDefault(m.getName(), 0) >= task.getEstimateHours())
                            .max(Comparator.comparingInt(m -> spareHours.getOrDefault(m.getName(), 0)))
                            .map(TeamMember::getName)
                            .orElse(null);
                    if (bestSpare != null) {
                        suggestions.add(new Suggestion(task.getTitle(),
                                "Reassign to " + bestSpare,
                                bestSpare + " has " + spareHours.get(bestSpare)
                                        + "h spare in the next 4 weeks and could take this on.",
                                base + 15));
                    } else if (task.getEstimateHours() > 16) {
                        suggestions.add(new Suggestion(task.getTitle(),
                                "Split into two smaller tasks",
                                "No one has enough spare capacity for the full "
                                        + task.getEstimateHours() + "h; splitting it lets two people share the load.",
                                base + 10));
                    } else {
                        suggestions.add(new Suggestion(task.getTitle(),
                                "Defer to next planning window",
                                "No spare capacity anywhere this window; it is due week " + task.getDueWeek()
                                        + ", so pushing it out is safer than overloading someone.",
                                base));
                    }
                }
                case "UNASSIGNED" -> {
                    String lightest = members.stream()
                            .max(Comparator.comparingInt(m -> spareHours.getOrDefault(m.getName(), 0)))
                            .map(TeamMember::getName)
                            .orElse(null);
                    if (lightest != null) {
                        suggestions.add(new Suggestion(task.getTitle(),
                                "Assign to " + lightest,
                                lightest + " has the most spare capacity (" + spareHours.get(lightest) + "h).",
                                base + 5));
                    }
                }
                case "DEPENDENCY" -> suggestions.add(new Suggestion(task.getTitle(),
                        "Resolve the dependency first",
                        conflict.detail(),
                        base + 5));
                default -> {
                }
            }
        }

        suggestions.sort(Comparator.comparingInt(Suggestion::score).reversed());
        return suggestions;
    }
}
