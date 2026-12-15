package rescue.models;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

// Keep the CSV spelling for display and compare complete equipment names for matching.
public final class Equipment {
    private final String description;
    private final Set<String> items = new HashSet<>();

    public Equipment(String description) {
        this.description = RequirementList.validate(description, "Equipment");
        if (!this.description.equalsIgnoreCase("None")) {
            for (String item : this.description.split(",")) {
                items.add(item.trim().toLowerCase(Locale.ROOT));
            }
        }
    }

    public boolean covers(Equipment required) {
        return items.containsAll(required.items);
    }

    @Override
    public String toString() { return description; }
}
