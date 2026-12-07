package rescue;

public class RescueIncident {
    // The manager assigns the ID when it accepts the report.
    private String incidentId;
    private final String condition;
    private final int animalCount;
    private final boolean immediateDanger;
    private final String environmentalRisk;
    private final String requiredSkills;
    private final String requiredEquipment;
    private final String reporterContact;
    private final String animalType;
    private final String location;
    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;
    private RescueTeam assignedTeam;

    public RescueIncident(String incidentId, String animalType, String location) {
        this(animalType, location, "Displaced", 1, false, "Low", "None", "None", "Unknown");
        registerWithId(incidentId);
    }

    public RescueIncident(String animalType, String location, String condition, int animalCount,
                         boolean immediateDanger, String environmentalRisk, String requiredSkills,
                         String requiredEquipment, String reporterContact) {
        if (animalCount < 1) {
            throw new IllegalArgumentException("Animal count must be at least 1.");
        }
        this.condition = condition;
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.environmentalRisk = environmentalRisk;
        this.requiredSkills = requiredSkills;
        this.requiredEquipment = requiredEquipment;
        this.reporterContact = reporterContact;
        this.animalType = animalType;
        this.location = location;
        status = IncidentStatus.PENDING_ASSIGNMENT;
    }

    void registerWithId(String id) {
        if (incidentId != null || id == null || id.isBlank()) {
            throw new IllegalArgumentException("A report needs one permanent ID.");
        }
        incidentId = id;
    }

    public void setPriority(int score, PriorityLevel level) {
        priorityScore = score;
        priorityLevel = level;
    }

    public int getPriorityScore() {
        return priorityScore;
    }

    public String getCondition() {
        return condition;
    }

    public int getAnimalCount() {
        return animalCount;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public String getEnvironmentalRisk() {
        return environmentalRisk;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public String getAnimalType() {
        return animalType;
    }

    public String getLocation() {
        return location;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public String getRequiredEquipment() {
        return requiredEquipment;
    }

    void restoreAssignment(IncidentStatus savedStatus, RescueTeam team) {
        // A finished rescue keeps its team reference but uses no active slot.
        if ((savedStatus == IncidentStatus.PENDING_ASSIGNMENT) != (team == null)) {
            throw new IllegalArgumentException("Assignment and incident status disagree.");
        }
        if (savedStatus == IncidentStatus.ASSIGNED || savedStatus == IncidentStatus.IN_PROGRESS) {
            assignTo(team);
        }
        assignedTeam = team;
        status = savedStatus;
    }

    void changeStatus(IncidentStatus next) {
        if (status == IncidentStatus.ASSIGNED && next == IncidentStatus.IN_PROGRESS) {
            status = next;
        } else if (status == IncidentStatus.IN_PROGRESS && next == IncidentStatus.COMPLETED) {
            // Keep the team reference for the report, but free its active slot once.
            assignedTeam.releaseSlot();
            status = next;
        } else {
            throw new IllegalStateException("Use ASSIGNED -> IN_PROGRESS -> COMPLETED.");
        }
    }

    public String getDetails() {
        return getSummary() + "\nCondition: " + condition + " | Animals: " + animalCount
                + " | Immediate danger: " + immediateDanger + " | Risk: " + environmentalRisk
                + "\nSkills: " + requiredSkills + " | Equipment: " + requiredEquipment
                + " | Reporter contact: " + reporterContact;
    }

    public void assignTo(RescueTeam team) {
        if (team == null || status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException("Assignment needs a team and a pending incident.");
        }
        if (!team.accepts(this)) {
            throw new IllegalArgumentException("Team is unavailable, full or missing a requirement.");
        }
        team.recordAssignment();
        assignedTeam = team;
        status = IncidentStatus.ASSIGNED;
    }

    public boolean isAssignedTo(RescueTeam team) {
        return assignedTeam != null && team != null
                && assignedTeam.getTeamId().equals(team.getTeamId());
    }

    public String getIncidentId() {
        return incidentId;
    }

    public String getSummary() {
        return incidentId + " | " + animalType + " | " + location + " | " + status
                + " | Priority: " + priorityLevel + " (" + priorityScore + ")"
                + " | Team: " + (assignedTeam == null ? "Unassigned" : assignedTeam.getTeamId());
    }

    public String getReporterContact() {
        return reporterContact;
    }

    public RescueTeam getAssignedTeam() {
        return assignedTeam;
    }
}
