package rescue;

import rescue.managers.TeamMatcher;
import rescue.models.RescueIncident;
import rescue.models.RescueTeam;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {
    private RescueIncident report(String location, String condition, String risk, String contact) {
        return new RescueIncident("Bird", location, condition, 1, false, risk, "None", "None", contact);
    }

    @Test
    void rejectInvalidReportFields() {
        assertThrows(IllegalArgumentException.class, () -> report(" ", "Injured", "Low", "Alex"));
        assertThrows(IllegalArgumentException.class, () -> report("Fort", "Typo", "Low", "Alex"));
        assertThrows(IllegalArgumentException.class, () -> report("Fort", "Injured", "Typo", "Alex"));
        assertThrows(IllegalArgumentException.class, () -> report("Fort", "Injured", "Low", " "));
    }

    @Test
    void rejectUnknownTeamCategory() {
        assertThrows(IllegalArgumentException.class,
                () -> new RescueTeam("T01", "Fort", "Bird,Unknown", "None", "None", true, 1));
    }

    @Test
    void preferAreaWithinPlaceName() {
        RescueTeam local = new RescueTeam("T02", "Colombo");
        RescueTeam other = new RescueTeam("T01", "Col");
        RescueIncident incident = report("Colombo Fort", "Injured", "Low", "Alex");
        assertEquals(List.of(local, other), new TeamMatcher().findSuitable(incident, List.of(other, local)));
    }
}
