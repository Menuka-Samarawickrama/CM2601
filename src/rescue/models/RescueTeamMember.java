package rescue.models;

public class RescueTeamMember extends StaffUser {
    private final RescueTeam team;

    public RescueTeamMember(String userId, String name, RescueTeam team) {
        super(userId, name);
        this.team = team;
    }

    @Override
    public boolean canUpdate(RescueIncident incident) {
        return incident.isAssignedTo(team);
    }
}
