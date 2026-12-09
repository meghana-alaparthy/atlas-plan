package com.atlasplan.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Consumes plan events off the bus and keeps a readable activity feed.
 * In a deployed setup this is where a notification, audit log, or
 * downstream service would plug in; here it records and logs.
 */
@Component
public class PlanEventListener {

    private static final Logger log = LoggerFactory.getLogger(PlanEventListener.class);

    private final List<PlanEvent> handled = new CopyOnWriteArrayList<>();

    public PlanEventListener(EventBus bus) {
        bus.subscribe(EventBus.TOPIC_PLAN_UPDATES, this::onPlanUpdate);
        bus.subscribe(EventBus.TOPIC_TASK_EVENTS, this::onTaskEvent);
        bus.subscribe(EventBus.TOPIC_CONFLICTS, this::onConflict);
    }

    public void onPlanUpdate(PlanEvent event) {
        handled.add(event);
        log.info("plan-updated project={} task={} {}", event.projectId(), event.taskId(), event.message());
    }

    public void onTaskEvent(PlanEvent event) {
        handled.add(event);
        log.info("task-event {} project={} task={} {}", event.type(), event.projectId(), event.taskId(), event.message());
    }

    public void onConflict(PlanEvent event) {
        handled.add(event);
        log.warn("conflict project={} task={} {}", event.projectId(), event.taskId(), event.message());
    }

    public List<PlanEvent> handledEvents() {
        return List.copyOf(handled);
    }
}
