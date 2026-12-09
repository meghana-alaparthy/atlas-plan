package com.atlasplan.events;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventBusTest {

    @Test
    void deliversToSubscribersOfTheSameTopicOnly() {
        EventBus bus = new EventBus();
        List<PlanEvent> planEvents = new ArrayList<>();
        List<PlanEvent> taskEvents = new ArrayList<>();
        bus.subscribe(EventBus.TOPIC_PLAN_UPDATES, planEvents::add);
        bus.subscribe(EventBus.TOPIC_TASK_EVENTS, taskEvents::add);

        bus.publish(EventBus.TOPIC_PLAN_UPDATES,
                PlanEvent.of(EventBus.TOPIC_PLAN_UPDATES, "PLAN_OPTIMIZED", 1L, null, "plan rebuilt"));

        assertEquals(1, planEvents.size());
        assertTrue(taskEvents.isEmpty(), "task subscribers should not see plan events");
        assertEquals(1, bus.recentEvents().size());
    }

    @Test
    void recentEventsAreNewestFirst() {
        EventBus bus = new EventBus();
        bus.publish(EventBus.TOPIC_PLAN_UPDATES,
                PlanEvent.of(EventBus.TOPIC_PLAN_UPDATES, "FIRST", 1L, null, "first"));
        bus.publish(EventBus.TOPIC_PLAN_UPDATES,
                PlanEvent.of(EventBus.TOPIC_PLAN_UPDATES, "SECOND", 1L, null, "second"));

        assertEquals("SECOND", bus.recentEvents().get(0).type());
        assertEquals("FIRST", bus.recentEvents().get(1).type());
    }
}
