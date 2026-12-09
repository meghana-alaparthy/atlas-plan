package com.atlasplan.dto;

public record Conflict(String kind, Long taskId, String title, String detail) {
    public static Conflict overCapacity(Long taskId, String title, String detail) {
        return new Conflict("OVER_CAPACITY", taskId, title, detail);
    }

    public static Conflict missedDeadline(Long taskId, String title, String detail) {
        return new Conflict("MISSED_DEADLINE", taskId, title, detail);
    }

    public static Conflict dependency(Long taskId, String title, String detail) {
        return new Conflict("DEPENDENCY", taskId, title, detail);
    }

    public static Conflict unassigned(Long taskId, String title, String detail) {
        return new Conflict("UNASSIGNED", taskId, title, detail);
    }
}
