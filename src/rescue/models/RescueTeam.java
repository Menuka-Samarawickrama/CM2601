package rescue.models;

import rescue.exceptions.InvalidTeamException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class RescueTeam {
    private final String teamId;
    private final String area;
    private final ArrayList<RescueTeamMember> members = new ArrayList<>();
    private final String animalCategories;
    private final String skills;
    private final Equipment equipment;
    private final int maxIncidents;
    private final boolean availableForDuty;
    private int activeIncidents;

    public RescueTeam(String teamId, String area) {
        this(teamId, area, "Bird", "Handling", "Carrier", true, 1);
    }

    public RescueTeam(String teamId, String area, String animalCategories, String skills,
                      String equipment, boolean availableForDuty, int maxIncidents) {
        if (teamId == null || teamId.isBlank() || area == null || area.isBlank())
            throw new InvalidTeamException("Team ID and area are required.");
        if (animalCategories == null) throw new InvalidTeamException("Animal categories are required.");
        for (String animal : animalCategories.split(",", -1)) {
            if (!Animal.validType(animal.trim()))
                throw new InvalidTeamException("Unknown animal category: " + animal);
        }
        if (maxIncidents < 1) {
            throw new InvalidTeamException("Capacity must be at least 1.");
        }
        this.teamId = teamId;
        this.area = area;
        this.animalCategories = animalCategories;
        this.skills = RequirementList.validate(skills, "Skills");
        this.equipment = new Equipment(equipment);
        this.availableForDuty = availableForDuty;
        this.maxIncidents = maxIncidents;
    }

    public RescueTeamMember addMember(String id, String name) {
        RescueTeamMember member = new RescueTeamMember(id, name, this);
        members.add(member);
        return member;
    }

    public int getActiveIncidents() {
        return activeIncidents;
    }

    public ArrayList<RescueTeamMember> getMembers() {
        return new ArrayList<>(members);
    }

    private Set<String> items(String commaSeparated) {
        Set<String> result = new HashSet<>();
        for (String item : commaSeparated.split(",")) {
            String value = item.trim().toLowerCase(Locale.ROOT);
            if (!value.isEmpty() && !value.equals("none")) {
                result.add(value);
            }
        }
        return result;
    }

    public boolean accepts(RescueIncident incident) {
        // Match complete items: "carrier bag" alone cannot satisfy "carrier".
        return availableForDuty && activeIncidents < maxIncidents
                && items(animalCategories).contains(incident.getAnimalType().toLowerCase(Locale.ROOT))
                && items(skills).containsAll(items(incident.getRequiredSkills()))
                && hasEquipment(incident);
    }

    boolean hasEquipment(RescueIncident incident) {
        return equipment.covers(incident.equipmentNeeded());
    }

    void releaseSlot() {
        if (activeIncidents == 0) {
            throw new IllegalStateException("No active assignment to release.");
        }
        activeIncidents--;
    }

    void recordAssignment() {
        // An on-duty team can have several assignments, up to its capacity.
        if (!availableForDuty || activeIncidents >= maxIncidents) {
            throw new IllegalStateException("Team cannot accept another incident.");
        }
        activeIncidents++;
    }

    public String getStatus() {
        if (!availableForDuty) {
            return "UNAVAILABLE";
        }
        if (activeIncidents > 0) {
            return "ASSIGNED";
        }
        return "AVAILABLE";
    }

    public String getDetails() {
        ArrayList<String> names = new ArrayList<>();
        for (RescueTeamMember member : members) {
            names.add(member.getName());
        }
        return teamId + " | " + area + " | " + getStatus() + " | Load: " + activeIncidents
                + "/" + maxIncidents + "\nMembers: " + names + " | Animals: " + animalCategories
                + " | Skills: " + skills + " | Equipment: " + equipment;
    }

    public String getArea() {
        return area;
    }

    public String getTeamId() {
        return teamId;
    }

    public String getAnimalCategories() {
        return animalCategories;
    }

    public String getSkills() {
        return skills;
    }

    public String getEquipment() {
        return equipment.toString();
    }

    public boolean getAvailableForDuty() {
        return availableForDuty;
    }

    public int getMaxIncidents() {
        return maxIncidents;
    }
}
