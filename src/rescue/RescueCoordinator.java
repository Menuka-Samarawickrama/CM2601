package rescue;

public class RescueCoordinator extends StaffUser {
    public RescueCoordinator(String userId, String name) {
        super(userId, name);
    }

    @Override
    public boolean canUpdate(RescueIncident incident) {
        return true;
    }
}
