package rescue.managers;

import rescue.models.IncidentStatus;
import rescue.models.RescueIncident;
import rescue.models.RescueTeam;
import rescue.models.StaffUser;

import rescue.exceptions.DuplicateIncidentIdException;
import rescue.exceptions.InvalidTeamException;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class IncidentManager {
    // FileManager rebuilds these lists from CSV when the application starts.
    private final ArrayList<RescueIncident> incidents = new ArrayList<>();
    private final ArrayList<RescueTeam> teams = new ArrayList<>();
    private final PriorityCalculator calculator = new PriorityCalculator();
    private final TeamMatcher matcher = new TeamMatcher();
    private long nextIncidentNumber = 1;

    public synchronized String reportIncident(RescueIncident incident) {
        String id = String.format(java.util.Locale.ROOT, "R%03d", nextIncidentNumber);
        restoreIncident(id, incident);
        return id;
    }

    private record PreparedReport(String id, RescueIncident incident, int score) {}

    // Workers prepare each incoming report independently. Publish the entire batch only
    // after every score is ready, so a worker failure cannot leave a partial intake.
    public synchronized List<String> reportConcurrently(List<RescueIncident> reports) {
        if (reports.isEmpty()) return List.of();
        var seen = new java.util.HashSet<RescueIncident>();
        for (RescueIncident report : reports) {
            if (report == null || report.getIncidentId() != null || !seen.add(report))
                throw new DuplicateIncidentIdException("Each input must be a distinct new report.");
        }
        ExecutorService workers = Executors.newFixedThreadPool(Math.min(4, reports.size()));
        try {
            List<CompletableFuture<PreparedReport>> tasks = new ArrayList<>();
            for (int i = 0; i < reports.size(); i++) {
                RescueIncident report = reports.get(i);
                long number = nextIncidentNumber + i;
                tasks.add(CompletableFuture.supplyAsync(() -> {
                    String id = String.format(java.util.Locale.ROOT, "R%03d", number);
                    return new PreparedReport(id, report, calculator.calculateScore(report));
                }, workers));
            }
            CompletableFuture.allOf(tasks.toArray(new CompletableFuture<?>[0])).join();
            List<String> ids = new ArrayList<>();
            for (CompletableFuture<PreparedReport> task : tasks) {
                PreparedReport result = task.join();
                storeIncident(result.id(), result.incident(), result.score());
                ids.add(result.id());
            }
            return ids;
        } finally {
            workers.shutdown();
        }
    }

    void restoreIncident(String id, RescueIncident incident) {
        storeIncident(id, incident, calculator.calculateScore(incident));
    }

    private void storeIncident(String id, RescueIncident incident, int score) {
        if (viewIncident(id) != null) throw new DuplicateIncidentIdException("Duplicate incident ID: " + id);
        if (!id.matches("R[0-9]{3,10}")) {
            throw new IllegalArgumentException("Invalid or duplicate incident ID: " + id);
        }
        long number = Long.parseLong(id.substring(1));
        if (number < 1 || !id.equals(String.format(java.util.Locale.ROOT, "R%03d", number))) {
            throw new IllegalArgumentException("Invalid incident ID: " + id);
        }
        incident.registerWithId(id);
        incident.setPriority(score, calculator.classify(score));
        incidents.add(incident);
        nextIncidentNumber = Math.max(nextIncidentNumber, number + 1);
    }

    public synchronized ArrayList<RescueIncident> listPendingByPriority() {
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

    public synchronized RescueIncident viewIncident(String id) {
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

    public synchronized List<RescueTeam> findSuitableRescueTeams(String id) {
        RescueIncident incident = requireIncident(id);
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException("Only pending incidents need an assignment.");
        }
        return matcher.findSuitable(incident, teams);
    }

    // Hold the manager lock while workers read, so team loads stay consistent.
    // Workers call the read-only matcher directly and never need the manager lock.
    public synchronized Map<String, List<RescueTeam>> findTeamsConcurrently() {
        List<RescueIncident> pending = listPendingByPriority();
        Map<String, List<RescueTeam>> results = new LinkedHashMap<>();
        if (pending.isEmpty()) {
            return results;
        }

        ExecutorService workers = Executors.newFixedThreadPool(Math.min(4, pending.size()));
        List<CompletableFuture<List<RescueTeam>>> searches = new ArrayList<>();
        try {
            // Submit every search before waiting, so several incidents can be checked together.
            for (RescueIncident incident : pending) {
                searches.add(CompletableFuture.supplyAsync(
                        () -> matcher.findSuitable(incident, teams), workers));
            }
            CompletableFuture.allOf(searches.toArray(new CompletableFuture<?>[0])).join();
            // Task i belongs to incident i, even when a later task finishes first.
            for (int i = 0; i < pending.size(); i++) {
                results.put(pending.get(i).getIncidentId(), searches.get(i).join());
            }
            return results;
        } finally {
            workers.shutdown();
        }
    }

    // The capacity check and the assignment run together under one lock.
    public synchronized void assignTeam(String id, String teamId) {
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

    public synchronized void updateStatus(String id, IncidentStatus next, StaffUser actor) {
        RescueIncident incident = requireIncident(id);
        if (!actor.canUpdate(incident)) {
            throw new IllegalArgumentException("Only the coordinator or assigned team can update this incident.");
        }
        incident.changeStatus(next);
    }

    public synchronized String generateRescueReport() {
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

    public synchronized void registerTeam(RescueTeam team) {
        for (RescueTeam existing : teams) {
            if (existing.getTeamId().equalsIgnoreCase(team.getTeamId())) {
                throw new InvalidTeamException("That team ID is already registered.");
            }
        }
        teams.add(team);
    }

    // The menu can display the records without adding to the manager's own lists.
    public synchronized ArrayList<RescueIncident> getIncidents() {
        return new ArrayList<>(incidents);
    }

    public synchronized ArrayList<RescueTeam> getTeams() {
        return new ArrayList<>(teams);
    }
}
