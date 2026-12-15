package rescue.managers;

import rescue.models.RescueIncident;
import rescue.models.StaffUser;

public class RescueCoordinator extends StaffUser {
    public RescueCoordinator(String userId, String name) {
        super(userId, name);
    }

    @Override
    public boolean canUpdate(RescueIncident incident) {
        return true;
    }
}
