package rescue;

import rescue.managers.FileManager;
import rescue.managers.IncidentManager;
import rescue.models.IncidentStatus;
import rescue.models.RescueIncident;
import rescue.models.RescueTeam;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

class FileManagerTest {
    @TempDir Path folder; // JUnit provides a disposable folder for every test.

    @Test @DisplayName("T11 - Reload an assignment, contact, workload and next ID")
    void reloadAssignment() throws IOException {
        FileManager files = new FileManager(folder);
        IncidentManager manager = new IncidentManager();
        RescueTeam team = new RescueTeam("T01", "Fort");
        team.addMember("M01", "Ravi");
        manager.registerTeam(team);
        RescueIncident incident = new RescueIncident("Bird", "Fort", "Injured", 1,
                false, "Low", "Handling", "Carrier", "Demo, A");
        String id = manager.reportIncident(incident);
        manager.assignTeam(id, "T01");
        files.saveTeams(manager);
        files.saveIncidents(manager);

        IncidentManager restored = files.loadRecords();
        RescueIncident saved = restored.viewIncident(id);
        assertEquals(IncidentStatus.ASSIGNED, saved.getStatus());
        assertEquals("Demo, A", saved.getReporterContact());
        assertEquals("T01", saved.getAssignedTeam().getTeamId());
        assertEquals(1, saved.getAssignedTeam().getActiveIncidents());
        assertEquals("R002", restored.reportIncident(new RescueIncident("Bird", "Fort",
                "Displaced", 1, false, "Low", "None", "None", "Demo")));
    }

    @Test @DisplayName("T12 - Identify an invalid CSV header and preserve the file")
    void invalidHeader() throws IOException {
        Path csv = folder.resolve("teams.csv");
        Files.writeString(csv, "wrong,header\n");
        IOException error = assertThrows(IOException.class, () -> new FileManager(folder).loadRecords());
        assertTrue(error.getMessage().contains("teams.csv"));
        assertEquals("wrong,header\n", Files.readString(csv));
    }
}
