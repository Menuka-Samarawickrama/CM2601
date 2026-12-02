package rescue;

import java.util.ArrayList;

public class IncidentManager {
    // These lists belong to one run of the application. CSV storage comes later.
    private final ArrayList<RescueIncident> incidents = new ArrayList<>();
    private final ArrayList<RescueTeam> teams = new ArrayList<>();
    private int nextIncidentNumber = 1;

    public String reportIncident(RescueIncident incident) {
        String id = String.format(java.util.Locale.ROOT, "R%03d", nextIncidentNumber);
        incident.registerWithId(id);
        incidents.add(incident);
        nextIncidentNumber++;
        return id;
    }

    public RescueIncident viewIncident(String id) {
        for (RescueIncident incident : incidents) {
            if (incident.getIncidentId().equalsIgnoreCase(id)) {
                return incident;
            }
        }
        return null;
    }

    public void registerTeam(RescueTeam team) {
        for (RescueTeam existing : teams) {
            if (existing.getTeamId().equalsIgnoreCase(team.getTeamId())) {
                throw new IllegalArgumentException("That team ID is already registered.");
            }
        }
        teams.add(team);
    }

    // The menu can display the records without adding to the manager's own lists.
    public ArrayList<RescueIncident> getIncidents() {
        return new ArrayList<>(incidents);
    }

    public ArrayList<RescueTeam> getTeams() {
        return new ArrayList<>(teams);
    }
}
