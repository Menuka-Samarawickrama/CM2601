package rescue;

import rescue.managers.FileManager;
import rescue.managers.IncidentManager;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class MenuRecoveryTest {
    @TempDir Path folder;

    // Force a write error independently of the operating system's permissions.
    private String runWithFailedSave(boolean breakReload) throws IOException {
        FileManager files = new FileManager(folder) {
            @Override
            public void saveIncidents(IncidentManager manager) throws IOException {
                if (breakReload) Files.delete(folder.resolve("incidents.csv"));
                throw new IOException("Simulated save failure");
            }
        };
        FileManager setup = new FileManager(folder);
        IncidentManager empty = new IncidentManager();
        setup.saveIncidents(empty);
        setup.saveTeams(empty);
        String choices = "3\nBird\nFort\nInjured\n1\nNo\nLow\nNone\nNone\nAlex\n1\n0\n";
        InputStream originalInput = System.in;
        PrintStream originalOutput = System.out;
        PrintStream originalError = System.err;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(output)) {
            System.setIn(new ByteArrayInputStream(choices.getBytes(StandardCharsets.UTF_8)));
            System.setOut(capture);
            System.setErr(capture);
            Main.run(files);
        } finally {
            System.setIn(originalInput);
            System.setOut(originalOutput);
            System.setErr(originalError);
        }
        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void failedSaveRestoresRecordsAndContinues() throws IOException {
        String output = runWithFailedSave(false);
        assertTrue(output.contains("Reloaded saved records."));
        assertEquals(3, output.split("Urban Wildlife Rescue", -1).length - 1);
        assertFalse(output.contains("R001"));
    }

    @Test
    void failedReloadClosesMenu() throws IOException {
        String output = runWithFailedSave(true);
        assertTrue(output.contains("Could not reload saved records. Closing the menu"));
        assertEquals(1, output.split("Urban Wildlife Rescue", -1).length - 1);
    }
}
