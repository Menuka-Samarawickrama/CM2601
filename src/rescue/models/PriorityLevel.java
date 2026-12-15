package rescue.models;

// Urgency is independent of workflow status: a pending incident can be critical.
public enum PriorityLevel {
    CRITICAL, HIGH, MEDIUM, LOW
}
