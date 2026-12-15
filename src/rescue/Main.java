package rescue;

import rescue.managers.FileManager;
import rescue.managers.IncidentManager;
import rescue.managers.RescueCoordinator;
import rescue.models.Animal;
import rescue.models.IncidentStatus;
import rescue.models.RescueIncident;
import rescue.models.RescueTeam;
import rescue.models.StaffUser;

import java.io.IOException;
import java.nio.file.Path;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.List;
import java.util.Map;

public class Main {
    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        Path data = args.length == 0 ? Path.of("data") : Path.of(args[0]);
        FileManager files = new FileManager(data);
        try {
            run(files);
        } catch (IOException error) {
            LOG.warning("File error: " + error.getMessage());
            System.err.println("Check the files in " + data.toAbsolutePath());
        }
    }

    static void run(FileManager files) throws IOException {
        IncidentManager manager = files.loadRecords();
        StaffUser coordinator = new RescueCoordinator("C01", "Nila");
        System.out.println("Loaded " + manager.getTeams().size() + " teams and "
                + manager.getIncidents().size() + " incidents.");

        try (Scanner input = new Scanner(System.in)) {
            while (true) {
                System.out.println("\nUrban Wildlife Rescue");
                System.out.println("1. View incidents\n2. Check who can update an incident");
                System.out.println("3. Report incident\n4. Look up incident by ID");
                System.out.println("5. Register team\n6. View teams");
                System.out.println("7. View pending incidents by priority");
                System.out.println("8. Find suitable rescue teams");
                System.out.println("9. Assign rescue team (coordinator)");
                System.out.println("10. Update incident status\n11. Generate rescue report");
                System.out.println("12. Find teams for all pending incidents concurrently");
                System.out.println("13. Enter and process a batch of rescue reports");
                System.out.println("0. Exit");
                String choice = text(input, "Choice");
                try {
                    switch (choice) {
                        case "1":
                            for (RescueIncident incident : manager.getIncidents()) {
                                System.out.println(incident.getSummary());
                            }
                            break;
                        case "2":
                            RescueIncident selected = lookup(input, manager);
                            if (selected != null) {
                                showPermission(coordinator, selected);
                                for (RescueTeam team : manager.getTeams()) {
                                    for (StaffUser member : team.getMembers()) {
                                        showPermission(member, selected);
                                    }
                                }
                            }
                            break;
                        case "3":
                            report(files, input, manager);
                            break;
                        case "4":
                            RescueIncident found = lookup(input, manager);
                            if (found != null) {
                                System.out.println(found.getDetails());
                            }
                            break;
                        case "5":
                            registerTeam(files, input, manager);
                            break;
                        case "6":
                            for (RescueTeam registered : manager.getTeams()) {
                                System.out.println(registered.getDetails());
                            }
                            break;
                        case "7":
                            for (RescueIncident pending : manager.listPendingByPriority()) {
                                System.out.println(pending.getSummary());
                            }
                            break;
                        case "8":
                        case "9":
                            // Option 8 previews matches; option 9 also lets the coordinator choose.
                            findTeams(files, input, manager, choice.equals("9"));
                            break;
                        case "10":
                            update(files, input, manager, coordinator);
                            break;
                        case "11":
                            String report = manager.generateRescueReport();
                            System.out.println(report);
                            files.writeReport(report);
                            System.out.println("Saved rescue-report.txt in the data directory");
                            break;
                        case "12":
                            showConcurrentMatches(manager);
                            break;
                        case "13":
                            int count = positiveNumber(input, "Number of reports");
                            List<RescueIncident> batch = new java.util.ArrayList<>();
                            for (int i = 0; i < count; i++) {
                                System.out.println("Report " + (i + 1));
                                batch.add(readReport(input));
                            }
                            List<String> ids = manager.reportConcurrently(batch);
                            files.saveIncidents(manager);
                            System.out.println("Registered batch: " + ids);
                            break;
                        case "0":
                            return;
                        default:
                            System.out.println("Choose an option from the menu.");
                    }
                } catch (IOException error) {
                    LOG.warning("File operation failed: " + error.getMessage());
                    // A save may have failed after a change in memory. Restore the saved state.
                    try {
                        manager = files.loadRecords();
                    } catch (IOException reloadError) {
                        System.err.println("Could not reload saved records. Closing the menu: "
                                + reloadError.getMessage());
                        return;
                    }
                    System.out.println("Reloaded saved records. Check file permissions before retrying.");
                } catch (IllegalArgumentException error) {
                    System.out.println(error.getMessage());
                }
            }
        } catch (NoSuchElementException endOfInput) {
            // Closing the console halfway through a form discards the unfinished record.
            System.out.println("Input closed.");
        }
    }

    private static void showConcurrentMatches(IncidentManager manager) {
        Map<String, List<RescueTeam>> results = manager.findTeamsConcurrently();
        if (results.isEmpty()) {
            System.out.println("No pending incidents.");
        }
        // The console thread prints the results so worker output never gets mixed together.
        for (Map.Entry<String, List<RescueTeam>> entry : results.entrySet()) {
            System.out.println("Incident " + entry.getKey());
            if (entry.getValue().isEmpty()) {
                System.out.println("  No suitable teams.");
            }
            for (RescueTeam team : entry.getValue()) {
                System.out.println("  " + team.getTeamId() + " | " + team.getArea());
            }
        }
    }

    private static void findTeams(FileManager files, Scanner input, IncidentManager manager, boolean assign) throws IOException {
        String id = text(input, "Incident ID");
        try {
            List<RescueTeam> matches = manager.findSuitableRescueTeams(id);
            if (matches.isEmpty()) {
                System.out.println("No suitable team. Incident remains pending.");
                return;
            }
            for (RescueTeam match : matches) {
                System.out.println(match.getDetails());
            }
            if (assign) {
                String teamId = text(input, "Enter a listed team ID");
                manager.assignTeam(id, teamId);
                files.saveIncidents(manager);
                LOG.info("Saved incident changes.");
                System.out.println("Assigned " + teamId + " to " + id);
            }
        } catch (IllegalArgumentException | IllegalStateException problem) {
            System.out.println(problem.getMessage());
        }
    }

    private static void update(FileManager files, Scanner input, IncidentManager manager, StaffUser coordinator) throws IOException {
        String id = text(input, "Incident ID");
        // Choose a staff identity for the console demo. Each member keeps its team reference.
        java.util.ArrayList<StaffUser> staff = new java.util.ArrayList<>();
        staff.add(coordinator);
        for (RescueTeam team : manager.getTeams()) {
            staff.addAll(team.getMembers());
        }
        for (int i = 0; i < staff.size(); i++) {
            StaffUser user = staff.get(i);
            System.out.println((i + 1) + ". " + user.getName() + " (" + user.getUserId() + ")");
        }
        int number = positiveNumber(input, "Acting staff number");
        if (number > staff.size()) {
            System.out.println("Unknown staff number.");
            return;
        }
        String next = choose(input, "Next status", "IN_PROGRESS", "COMPLETED");
        try {
            manager.updateStatus(id, IncidentStatus.valueOf(next), staff.get(number - 1));
            files.saveIncidents(manager);
            LOG.info("Saved incident changes.");
            System.out.println(id + " is now " + next);
        } catch (IllegalArgumentException | IllegalStateException problem) {
            System.out.println(problem.getMessage());
        }
    }

    private static RescueIncident lookup(Scanner input, IncidentManager manager) {
        RescueIncident incident = manager.viewIncident(text(input, "Incident ID"));
        if (incident == null) {
            System.out.println("Incident not found.");
        }
        return incident;
    }

    private static void showPermission(StaffUser user, RescueIncident incident) {
        // Same call, different rule: Java chooses the method for the actual staff role.
        System.out.println(user.getUserId() + " " + user.getName() + " can update "
                + incident.getIncidentId() + ": " + user.canUpdate(incident));
    }

    private static void report(FileManager files, Scanner input, IncidentManager manager) throws IOException {
        RescueIncident incident = readReport(input);
        String id = manager.reportIncident(incident);
        files.saveIncidents(manager);
        LOG.info("Saved incident changes.");
        System.out.println("Registered incident: " + id);
        System.out.println(incident.getSummary());
    }

    private static RescueIncident readReport(Scanner input) {
        String animal = choose(input, "Animal type", "Bird", "Reptile", "Mammal", "Amphibian",
                "Fish", "Invertebrate");
        String location = text(input, "Location");
        String condition = choose(input, "Condition", "Injured", "Trapped", "Displaced", "Abandoned");
        int count = positiveNumber(input, "Number of animals");
        boolean danger = choose(input, "Immediate danger", "Yes", "No").equals("Yes");
        String risk = choose(input, "Environmental risk", "Low", "Medium", "High");
        String skills = text(input, "Required skills (or None)");
        String equipment = text(input, "Required equipment (or None)");
        String contact = text(input, "Reporter contact");
        return new RescueIncident(animal, location, condition, count, danger,
                risk, skills, equipment, contact);
    }

    private static void registerTeam(FileManager files, Scanner input, IncidentManager manager) throws IOException {
        String id = text(input, "Team ID");
        String area = text(input, "Area");
        int memberCount = positiveNumber(input, "Number of members");
        String animals = text(input, "Animal categories (comma separated)");
        String skills = text(input, "Team skills");
        String equipment = text(input, "Team equipment");
        boolean onDuty = choose(input, "Available for duty", "Yes", "No").equals("Yes");
        int capacity = positiveNumber(input, "Maximum simultaneous incidents");
        RescueTeam team = new RescueTeam(id, area, animals, skills, equipment, onDuty, capacity);
        for (int i = 1; i <= memberCount; i++) {
            team.addMember(id + "-M" + i, text(input, "Name of member " + i));
        }
        try {
            manager.registerTeam(team);
            files.saveTeams(manager);
            LOG.info("Saved team registration.");
            System.out.println("Registered team: " + id);
        } catch (IllegalArgumentException duplicate) {
            System.out.println(duplicate.getMessage());
        }
    }

    private static String text(Scanner input, String prompt) {
        while (true) {
            System.out.print(prompt + ": ");
            String value = input.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Please enter a value.");
        }
    }

    private static String choose(Scanner input, String prompt, String... options) {
        while (true) {
            String answer = text(input, prompt + " (" + String.join("/", options) + ")");
            for (String option : options) {
                if (option.equalsIgnoreCase(answer)) {
                    return option; // Store one consistent spelling, even for lowercase input.
                }
            }
            System.out.println("Please choose one of the listed values.");
        }
    }

    private static int positiveNumber(Scanner input, String prompt) {
        while (true) {
            try {
                int number = Integer.parseInt(text(input, prompt));
                if (number > 0) {
                    return number;
                }
            } catch (NumberFormatException invalidNumber) {
                // A non-integer follows the same retry path as zero or a negative number.
            }
            System.out.println("Enter a positive whole number.");
        }
    }
}
