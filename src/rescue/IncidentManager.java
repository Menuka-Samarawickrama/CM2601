package rescue;

import java.util.ArrayList;

public class IncidentManager {
    // These lists belong to one run of the application. CSV storage comes later.
    private final ArrayList<RescueIncident> incidents = new ArrayList<>();
    private final ArrayList<RescueTeam> teams = new ArrayList<>();
    private final PriorityCalculator calculator = new PriorityCalculator();
    private int nextIncidentNumber = 1;

    public String reportIncident(RescueIncident incident) {
        String id = String.format(java.util.Locale.ROOT, "R%03d", nextIncidentNumber);
        int score = calculator.calculateScore(incident);
        incident.registerWithId(id);
        incident.setPriority(score, calculator.classify(score));
        incidents.add(incident);
        nextIncidentNumber++;
        return id;
    }

    public ArrayList<RescueIncident> listPendingByPriority() {
        ArrayList<RescueIncident> pending = new ArrayList<>();
        for (RescueIncident incident : incidents) {
            if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                pending.add(incident);
            }
        }
        // Sort a separate list. Equal scores keep their original reporting order.
        pending.sort((first, second) ->
                Integer.compare(second.getPriorityScore(), first.getPriorityScore()));
        return pending;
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
