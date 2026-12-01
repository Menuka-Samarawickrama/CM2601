package rescue;

import java.util.ArrayList;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        RescueTeam team = new RescueTeam("T01", "Colombo");
        RescueIncident first = new RescueIncident("R001", "Bird", "Colombo Fort");
        first.assignTo(team);

        ArrayList<RescueIncident> incidents = new ArrayList<>();
        incidents.add(first);
        incidents.add(new RescueIncident("R002", "Reptile", "Borella"));

        StaffUser coordinator = new RescueCoordinator("C01", "Nila");
        StaffUser member = new RescueTeamMember("M01", "Ravi", team);

        try (Scanner input = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                System.out.println("\nUrban Wildlife Rescue");
                System.out.println("1. View sample incidents");
                System.out.println("2. Check who can update an incident");
                System.out.println("0. Exit");
                if (!input.hasNextLine()) {
                    break;
                }
                String choice = input.nextLine().trim();
                switch (choice) {
                    case "1":
                        for (RescueIncident incident : incidents) {
                            System.out.println(incident.getSummary());
                        }
                        break;
                    case "2":
                        System.out.print("Incident ID: ");
                        if (!input.hasNextLine()) {
                            return;
                        }
                        RescueIncident selected = findIncident(incidents, input.nextLine().trim());
                        if (selected == null) {
                            System.out.println("Incident not found.");
                        } else {
                            showPermission(coordinator, selected);
                            showPermission(member, selected);
                        }
                        break;
                    case "0":
                        running = false;
                        break;
                    default:
                        System.out.println("Choose 1, 2 or 0.");
                }
            }
        }
    }

    private static RescueIncident findIncident(ArrayList<RescueIncident> incidents, String id) {
        for (RescueIncident incident : incidents) {
            if (incident.getIncidentId().equalsIgnoreCase(id)) {
                return incident;
            }
        }
        return null;
    }

    private static void showPermission(StaffUser user, RescueIncident incident) {
        // Java chooses the implementation belonging to the actual staff object.
        System.out.println(user.getUserId() + " " + user.getName()
                + " can update " + incident.getIncidentId() + ": " + user.canUpdate(incident));
    }
}
