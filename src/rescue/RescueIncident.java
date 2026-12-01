package rescue;

public class RescueIncident {
    private final String incidentId;
    private final String animalType;
    private final String location;
    private IncidentStatus status;
    private RescueTeam assignedTeam;

    public RescueIncident(String incidentId, String animalType, String location) {
        this.incidentId = incidentId;
        this.animalType = animalType;
        this.location = location;
        status = IncidentStatus.PENDING_ASSIGNMENT;
    }

    public void assignTo(RescueTeam team) {
        if (team == null || status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException("Assignment needs a team and a pending incident.");
        }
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
        return incidentId + " | " + animalType + " | " + location + " | " + status;
    }
}
