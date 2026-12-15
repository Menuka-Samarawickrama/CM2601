package rescue;

import rescue.managers.IncidentManager;
import rescue.models.RescueIncident;

import rescue.exceptions.DuplicateIncidentIdException;

import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BatchIntakeTest {
    // Both reports must reach scoring before either worker can continue.
    private RescueIncident observedReport(CyclicBarrier barrier, boolean danger) {
        return new RescueIncident("Bird", "Fort", "Injured", 1, danger, "Low", "None", "None", "Demo") {
            @Override public String getCondition() {
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                } catch (Exception failure) {
                    throw new AssertionError("Expected two concurrent scoring workers", failure);
                }
                return super.getCondition();
            }
        };
    }

    @Test void intakeScoresInParallelAndKeepsInputOrder() {
        IncidentManager manager = new IncidentManager();
        CyclicBarrier barrier = new CyclicBarrier(2);
        var ids = manager.reportConcurrently(List.of(observedReport(barrier, true), observedReport(barrier, false)));
        assertEquals(List.of("R001", "R002"), ids);
        assertEquals(6, manager.viewIncident("R001").getPriorityScore());
        assertEquals(3, manager.viewIncident("R002").getPriorityScore());
    }

    @Test void repeatedInputDoesNotRegisterHalfABatch() {
        IncidentManager manager = new IncidentManager();
        var report = observedReport(new CyclicBarrier(1), false);
        assertThrows(DuplicateIncidentIdException.class, () -> manager.reportConcurrently(List.of(report, report)));
        assertTrue(manager.getIncidents().isEmpty());
    }
}
