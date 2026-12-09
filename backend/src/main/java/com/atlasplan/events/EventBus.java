package com.atlasplan.events;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * In-memory event bus. It mirrors the shape of a Kafka-style topic bus —
 * publish to a topic, any number of consumers subscribed to that topic get
 * the event — but runs entirely in-process, so the app works offline with
 * no broker to install. Swapping in a real broker later means replacing
 * this one class, not the callers.
 */
@Component
public class EventBus {

    public static final String TOPIC_PLAN_UPDATES = "plan-updates";
    public static final String TOPIC_TASK_EVENTS = "task-events";
    public static final String TOPIC_CONFLICTS = "conflicts";

    private final Map<String, List<Consumer<PlanEvent>>> subscribers = new ConcurrentHashMap<>();
    private final List<PlanEvent> eventLog = new CopyOnWriteArrayList<>();

    public void subscribe(String topic, Consumer<PlanEvent> consumer) {
        subscribers.computeIfAbsent(topic, t -> new CopyOnWriteArrayList<>()).add(consumer);
    }

    public void publish(String topic, PlanEvent event) {
        eventLog.add(event);
        List<Consumer<PlanEvent>> consumers = subscribers.getOrDefault(topic, List.of());
        for (Consumer<PlanEvent> consumer : consumers) {
            consumer.accept(event);
        }
    }

    /** Most recent events first, newest at the head of the list. */
    public List<PlanEvent> recentEvents() {
        return List.copyOf(eventLog.reversed());
    }
}
