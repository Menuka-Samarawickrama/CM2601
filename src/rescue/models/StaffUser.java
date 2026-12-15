package rescue.models;

public abstract class StaffUser {
    private final String userId;
    private final String name;

    protected StaffUser(String userId, String name) {
        this.userId = userId;
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public String getUserId() {
        return userId;
    }

    public abstract boolean canUpdate(RescueIncident incident);
}
