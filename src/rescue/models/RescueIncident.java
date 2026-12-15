package rescue.models;

import rescue.exceptions.InvalidPriorityException;
import rescue.exceptions.MissingEquipmentException;
import rescue.exceptions.MissingLocationException;
import rescue.exceptions.UnavailableTeamException;

public class RescueIncident {
    // The manager assigns the ID when it accepts the report.
    private String incidentId;
    private final String condition;
    private final Animal animal;
    private final boolean immediateDanger;
    private final String environmentalRisk;
    private final String requiredSkills;
    private final Equipment requiredEquipment;
    private final String reporterContact;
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
        if (location == null || location.isBlank()) throw new MissingLocationException("Location is required.");
        if (reporterContact == null || reporterContact.isBlank())
            throw new IllegalArgumentException("Reporter contact is required.");
        if (condition == null || !java.util.List.of("Injured", "Trapped", "Displaced", "Abandoned").contains(condition))
            throw new InvalidPriorityException("Unknown condition.");
        if (environmentalRisk == null || !java.util.List.of("Low", "Medium", "High").contains(environmentalRisk))
            throw new InvalidPriorityException("Unknown environmental risk.");
        this.condition = condition;
        this.animal = new Animal(animalType, animalCount);
        this.immediateDanger = immediateDanger;
        this.environmentalRisk = environmentalRisk;
        this.requiredSkills = RequirementList.validate(requiredSkills, "Skills");
        this.requiredEquipment = new Equipment(requiredEquipment);
        this.reporterContact = reporterContact;
        this.location = location;
        status = IncidentStatus.PENDING_ASSIGNMENT;
    }

    public void registerWithId(String id) {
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
        return animal.count();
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
        return animal.type();
    }

    public String getLocation() {
        return location;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public String getRequiredEquipment() {
        return requiredEquipment.toString();
    }

    Equipment equipmentNeeded() { return requiredEquipment; }

    public void restoreAssignment(IncidentStatus savedStatus, RescueTeam team) {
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

    public void changeStatus(IncidentStatus next) {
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
        return getSummary() + "\nCondition: " + condition + " | Animals: " + animal.count()
                + " | Immediate danger: " + immediateDanger + " | Risk: " + environmentalRisk
                + "\nSkills: " + requiredSkills + " | Equipment: " + requiredEquipment
                + " | Reporter contact: " + reporterContact;
    }

    public void assignTo(RescueTeam team) {
        if (team == null || status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException("Assignment needs a team and a pending incident.");
        }
        if (!team.getAvailableForDuty() || team.getActiveIncidents() >= team.getMaxIncidents())
            throw new UnavailableTeamException("Team is unavailable or at capacity.");
        if (!team.hasEquipment(this))
            throw new MissingEquipmentException("Team lacks the required equipment.");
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
        return incidentId + " | " + animal.type() + " | " + location + " | " + status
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
