package rescue;

public class RescueTeam {
    private final String teamId;
    private final String area;

    public RescueTeam(String teamId, String area) {
        this.teamId = teamId;
        this.area = area;
    }

    public String getTeamId() {
        return teamId;
    }

    public String getArea() {
        return area;
    }
}
