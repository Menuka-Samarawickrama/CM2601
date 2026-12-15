package rescue;

import rescue.managers.FileManager;
import rescue.managers.PriorityCalculator;
import rescue.models.Animal;
import rescue.models.IncidentStatus;
import rescue.models.RescueIncident;
import rescue.models.RescueTeam;

import rescue.exceptions.InvalidAnimalException;
import rescue.exceptions.InvalidCsvException;
import rescue.exceptions.InvalidPriorityException;
import rescue.exceptions.InvalidTeamException;
import rescue.exceptions.MissingEquipmentException;
import rescue.exceptions.MissingLocationException;
import rescue.exceptions.RecordFileException;
import rescue.exceptions.UnavailableTeamException;

import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class RescueErrorTest {
    @Test void identifyInvalidRecords() {
        assertThrows(InvalidAnimalException.class, () -> new Animal("Unknown", 1));
        assertThrows(InvalidPriorityException.class, () -> new PriorityCalculator().classify(11));
        assertThrows(MissingLocationException.class, () -> new RescueIncident("R001", "Bird", " "));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam("", "Fort"));
    }

    @Test void distinguishMissingEquipmentFromAvailability() {
        var incident = new RescueIncident("Bird", "Fort", "Injured", 1, false, "Low", "None", "Net", "Demo");
        var busy = new RescueTeam("T01", "Fort", "Bird", "None", "Net", false, 1);
        assertThrows(UnavailableTeamException.class, () -> incident.assignTo(busy));
        assertThrows(MissingEquipmentException.class, () -> incident.assignTo(new RescueTeam("T02", "Fort")));
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
    }

    @Test void distinguishBadCsvFromFileAccess(@TempDir Path folder) throws Exception {
        var files = new FileManager(folder);
        assertThrows(RecordFileException.class, files::loadRecords);
        Files.writeString(folder.resolve("teams.csv"), "wrong header");
        assertThrows(InvalidCsvException.class, files::loadRecords);
        assertThrows(RecordFileException.class, () -> new FileManager(folder.resolve("missing")).writeReport("Demo"));
    }
}
