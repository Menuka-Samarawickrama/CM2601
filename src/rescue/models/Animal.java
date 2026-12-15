package rescue.models;

import rescue.exceptions.InvalidAnimalException;

public record Animal(String type, int count) {
    public Animal {
        if (!validType(type) || count < 1)
            throw new InvalidAnimalException("Use a recognised animal type and a positive count.");
    }

    static boolean validType(String type) {
        return java.util.List.of("Bird", "Mammal", "Reptile", "Amphibian", "Fish", "Invertebrate")
                .stream().anyMatch(name -> name.equalsIgnoreCase(type));
    }
}
