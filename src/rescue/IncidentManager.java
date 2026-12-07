package rescue;

import java.util.ArrayList;
import java.util.List;

public class IncidentManager {
    // FileManager rebuilds these lists from CSV when the application starts.
    private final ArrayList<RescueIncident> incidents = new ArrayList<>();
    private final ArrayList<RescueTeam> teams = new ArrayList<>();
    private final PriorityCalculator calculator = new PriorityCalculator();
    private final TeamMatcher matcher = new TeamMatcher();
    private long nextIncidentNumber = 1;

    public String reportIncident(RescueIncident incident) {
        String id = String.format(java.util.Locale.ROOT, "R%03d", nextIncidentNumber);
        restoreIncident(id, incident);
        return id;
    }

    void restoreIncident(String id, RescueIncident incident) {
        if (!id.matches("R[0-9]{3,10}") || viewIncident(id) != null) {
            throw new IllegalArgumentException("Invalid or duplicate incident ID: " + id);
        }
        long number = Long.parseLong(id.substring(1));
        if (number < 1 || !id.equals(String.format(java.util.Locale.ROOT, "R%03d", number))) {
            throw new IllegalArgumentException("Invalid incident ID: " + id);
        }
        int score = calculator.calculateScore(incident);
        incident.registerWithId(id);
        incident.setPriority(score, calculator.classify(score));
        incidents.add(incident);
        nextIncidentNumber = Math.max(nextIncidentNumber, number + 1);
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

    private RescueIncident requireIncident(String id) {
        RescueIncident incident = viewIncident(id);
        if (incident == null) {
            throw new IllegalArgumentException("Incident not found.");
        }
        return incident;
    }

    public List<RescueTeam> findSuitableRescueTeams(String id) {
        RescueIncident incident = requireIncident(id);
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException("Only pending incidents need an assignment.");
        }
        return matcher.findSuitable(incident, teams);
    }

    public void assignTeam(String id, String teamId) {
        RescueIncident incident = requireIncident(id);
        for (RescueTeam team : teams) {
            if (team.getTeamId().equalsIgnoreCase(teamId)) {
                // assignTo checks eligibility again because search results can go stale.
                incident.assignTo(team);
                return;
            }
        }
        throw new IllegalArgumentException("Team ID not found.");
    }

    public void updateStatus(String id, IncidentStatus next, StaffUser actor) {
        RescueIncident incident = requireIncident(id);
        if (!actor.canUpdate(incident)) {
            throw new IllegalArgumentException("Only the coordinator or assigned team can update this incident.");
        }
        incident.changeStatus(next);
    }

    public String generateRescueReport() {
        StringBuilder report = new StringBuilder("Rescue report");
        for (IncidentStatus status : IncidentStatus.values()) {
            report.append("\n").append(status);
            int count = 0;
            for (RescueIncident incident : incidents) {
                if (incident.getStatus() == status) {
                    report.append("\n  ").append(incident.getSummary());
                    count++;
                }
            }
            report.append("\nTotal: ").append(count).append("\n");
        }
        return report.toString();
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
