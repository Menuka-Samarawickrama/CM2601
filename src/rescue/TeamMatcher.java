package rescue;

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
                .comparing((RescueTeam t) -> !t.getArea().equalsIgnoreCase(incident.getLocation()))
                .thenComparingInt(RescueTeam::getActiveIncidents)
                .thenComparing(RescueTeam::getTeamId, String.CASE_INSENSITIVE_ORDER);
        suitable.sort(order);
        return suitable;
    }
}
