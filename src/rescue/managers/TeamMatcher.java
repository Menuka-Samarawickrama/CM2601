package rescue.managers;

import rescue.models.RescueIncident;
import rescue.models.RescueTeam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class TeamMatcher {
    public List<RescueTeam> findSuitable(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> suitable = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (team.accepts(incident)) {
                suitable.add(team);
            }
        }
        // Prefer the same area, then the smaller active workload. ID breaks a tie.
        Comparator<RescueTeam> order = Comparator
                .comparing((RescueTeam t) -> !inArea(t.getArea(), incident.getLocation()))
                .thenComparingInt(RescueTeam::getActiveIncidents)
                .thenComparing(RescueTeam::getTeamId, String.CASE_INSENSITIVE_ORDER);
        suitable.sort(order);
        return suitable;
    }

    // Compare complete area names within a location, e.g. Colombo in Colombo Fort.
    private boolean inArea(String area, String location) {
        String words = " " + location.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim() + " ";
        String name = area.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        return !name.isEmpty() && words.contains(" " + name + " ");
    }
}
