package rescue.models;

final class RequirementList {
    private RequirementList() {}

    static String validate(String text, String field) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(field + " is required. Enter None if empty.");
        }
        // Keep trailing empty items so "Carrier," is rejected too.
        String[] items = text.split(",", -1);
        for (String item : items) {
            if (item.isBlank()) {
                throw new IllegalArgumentException(field + " contains an empty item.");
            }
            if (items.length > 1 && item.trim().equalsIgnoreCase("None")) {
                throw new IllegalArgumentException("Use None by itself for " + field + ".");
            }
        }
        return text.trim();
    }
}
