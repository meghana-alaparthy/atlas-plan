package com.atlasplan.events;

import java.time.Instant;

/**
 * A plan event, published whenever the plan changes. The in-memory
 * {@link EventBus} carries these the same way a message topic would:
 * producers publish, consumers subscribe, and nobody blocks on the other side.
 */
public record PlanEvent(String topic, String type, Long projectId, Long taskId,
                        String message, Instant occurredAt) {

    public static PlanEvent of(String topic, String type, Long projectId, Long taskId, String message) {
        return new PlanEvent(topic, type, projectId, taskId, message, Instant.now());
    }
}
