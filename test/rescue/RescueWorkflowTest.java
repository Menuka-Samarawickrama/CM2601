package rescue;

import rescue.managers.IncidentManager;
import rescue.managers.PriorityCalculator;
import rescue.models.IncidentStatus;
import rescue.models.PriorityLevel;
import rescue.models.RescueIncident;
import rescue.models.RescueTeam;
import rescue.models.StaffUser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class RescueWorkflowTest {
    private IncidentManager manager;
    private RescueTeam team;
    private RescueIncident bird;
    private String id;

    // Start every test with a fresh manager and one pending bird rescue.
    @BeforeEach
    void setUp() {
        manager = new IncidentManager();
        team = new RescueTeam("T01", "Fort");
        manager.registerTeam(team);
        bird = report("Bird");
        id = manager.reportIncident(bird);
    }

    private RescueIncident report(String animal) {
        return new RescueIncident(animal, "Fort", "Injured", 2, true, "Medium",
                "Handling", "Carrier", "Demo");
    }

    @Test @DisplayName("T01 - Generate unique IDs and look up a report")
    void registerIncident() {
        assertEquals("R001", id);
        assertEquals("R002", manager.reportIncident(report("Reptile")));
        assertSame(bird, manager.viewIncident("r001"));
    }

    @Test @DisplayName("T02 - Reject a duplicate team ID")
    void duplicateTeam() {
        assertThrows(IllegalArgumentException.class,
                () -> manager.registerTeam(new RescueTeam("t01", "Other")));
        assertEquals(1, manager.getTeams().size());
    }

    @Test @DisplayName("T03 - Calculate critical score from four inputs")
    void calculatePriority() {
        // Injured (3) + immediate danger (3) + two animals (1) + medium risk (1).
        assertEquals(8, bird.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, new PriorityCalculator().classify(8));
    }

    @Test @DisplayName("T04 - Classify both sides of every priority cutoff")
    void priorityBoundaries() {
        PriorityCalculator calculator = new PriorityCalculator();
        assertEquals(PriorityLevel.LOW, calculator.classify(2));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(3));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(4));
        assertEquals(PriorityLevel.HIGH, calculator.classify(5));
        assertEquals(PriorityLevel.HIGH, calculator.classify(7));
        assertEquals(PriorityLevel.CRITICAL, calculator.classify(8));
    }

    @Test @DisplayName("T05 - Reject a zero animal count")
    void invalidCount() {
        assertThrows(IllegalArgumentException.class, () -> new RescueIncident(
                "Bird", "Fort", "Injured", 0, true, "Low", "Handling", "None", "Demo"));
    }

    @Test @DisplayName("T06 - Leave an incompatible incident pending")
    void noMatch() {
        String other = manager.reportIncident(report("Reptile"));
        assertTrue(manager.findSuitableRescueTeams(other).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> manager.assignTeam(other, "T01"));
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.viewIncident(other).getStatus());
        assertEquals(0, team.getActiveIncidents());
    }

    @Test @DisplayName("T07 - Reject status updates from a different team")
    void wrongMember() {
        manager.assignTeam(id, "T01");
        StaffUser outsider = new RescueTeam("T02", "Fort").addMember("M02", "Alex");
        assertThrows(IllegalArgumentException.class,
                () -> manager.updateStatus(id, IncidentStatus.IN_PROGRESS, outsider));
        assertEquals(IncidentStatus.ASSIGNED, bird.getStatus());
    }

    @Test @DisplayName("T08 - Complete a rescue and release its slot exactly once")
    void completeRescue() {
        StaffUser member = team.addMember("M01", "Ravi");
        manager.assignTeam(id, "T01");
        assertEquals(1, team.getActiveIncidents());
        assertThrows(IllegalStateException.class,
                () -> manager.updateStatus(id, IncidentStatus.COMPLETED, member));
        manager.updateStatus(id, IncidentStatus.IN_PROGRESS, member);
        manager.updateStatus(id, IncidentStatus.COMPLETED, member);
        assertThrows(IllegalStateException.class,
                () -> manager.updateStatus(id, IncidentStatus.COMPLETED, member));
        assertEquals(0, team.getActiveIncidents());
        assertTrue(manager.generateRescueReport().contains("COMPLETED\n  R001"));
    }

    @Test @DisplayName("T09 - Return concurrent matches under the correct incident IDs")
    void concurrentSearch() {
        String reptile = manager.reportIncident(report("Reptile"));
        Map<String, List<RescueTeam>> matches = manager.findTeamsConcurrently();
        assertEquals(2, matches.size());
        assertEquals(List.of(team), matches.get(id));
        assertTrue(matches.get(reptile).isEmpty());
        assertEquals(0, team.getActiveIncidents());
    }

    @Test @DisplayName("T10 - Two simultaneous requests compete for one slot")
    void competingAssignments() throws Exception {
        String second = manager.reportIncident(report("Bird"));
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);
        try {
            Future<Boolean> firstClaim = workers.submit(() -> claimSlot(start, id));
            Future<Boolean> secondClaim = workers.submit(() -> claimSlot(start, second));
            assertNotEquals(firstClaim.get(5, TimeUnit.SECONDS), secondClaim.get(5, TimeUnit.SECONDS));
            assertEquals(1, team.getActiveIncidents());
            assertEquals(1, manager.listPendingByPriority().size());
        } finally {
            workers.shutdownNow();
        }
    }

    private boolean claimSlot(CyclicBarrier start, String incidentId) throws Exception {
        start.await(5, TimeUnit.SECONDS); // Both workers reach this point before either can proceed.
        try {
            manager.assignTeam(incidentId, team.getTeamId());
            return true;
        } catch (IllegalArgumentException fullTeam) {
            return false;
        }
    }
}
