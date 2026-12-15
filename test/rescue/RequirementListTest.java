package rescue;

import rescue.models.RescueIncident;
import rescue.models.RescueTeam;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RequirementListTest {
    @Test
    void rejectEmptyItemsAndMixedNone() {
        for (String invalid : new String[]{"", ",,,", "Handling,", ",Handling", "None,Handling", "Carrier, none"}) {
            assertThrows(IllegalArgumentException.class, () -> new RescueTeam(
                    "T01", "Fort", "Bird", invalid, "Carrier", true, 1));
            assertThrows(IllegalArgumentException.class, () -> new RescueIncident(
                    "Bird", "Fort", "Injured", 1, false, "Low", "None", invalid, "Alex"));
        }
    }

    @Test
    void acceptNamedItemsAndStandaloneNone() {
        RescueTeam team = new RescueTeam("T01", "Fort", "Bird", "Handling, Climbing", "None", true, 1);
        RescueIncident incident = new RescueIncident("Bird", "Fort", "Injured", 1,
                false, "Low", "Climbing", " none ", "Alex");
        assertTrue(team.accepts(incident));
    }
}
