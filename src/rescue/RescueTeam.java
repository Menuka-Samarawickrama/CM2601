package rescue;

import java.util.ArrayList;

public class RescueTeam {
    private final String teamId;
    private final String area;
    private final ArrayList<RescueTeamMember> members = new ArrayList<>();
    private final String animalCategories;
    private final String skills;
    private final String equipment;
    private final int maxIncidents;
    private final boolean availableForDuty;
    private int activeIncidents;

    public RescueTeam(String teamId, String area) {
        this(teamId, area, "Bird", "Handling", "Carrier", true, 1);
    }

    public RescueTeam(String teamId, String area, String animalCategories, String skills,
                      String equipment, boolean availableForDuty, int maxIncidents) {
        if (maxIncidents < 1) {
            throw new IllegalArgumentException("Capacity must be at least 1.");
        }
        this.teamId = teamId;
        this.area = area;
        this.animalCategories = animalCategories;
        this.skills = skills;
        this.equipment = equipment;
        this.availableForDuty = availableForDuty;
        this.maxIncidents = maxIncidents;
    }

    public RescueTeamMember addMember(String id, String name) {
        RescueTeamMember member = new RescueTeamMember(id, name, this);
        members.add(member);
        return member;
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
}
