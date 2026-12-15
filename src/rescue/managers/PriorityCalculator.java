package rescue.managers;

import rescue.models.PriorityLevel;
import rescue.models.RescueIncident;

import rescue.exceptions.InvalidPriorityException;

public class PriorityCalculator {
    // Coursework scoring model: add four factors. The possible total is 0 to 10.
    public int calculateScore(RescueIncident incident) {
        int score;
        switch (incident.getCondition()) {
            case "Injured": score = 3; break;
            case "Trapped": score = 2; break;
            case "Abandoned": score = 1; break;
            case "Displaced": score = 0; break;
            default: throw new InvalidPriorityException("Unknown condition.");
        }
        if (incident.isImmediateDanger()) {
            score += 3;
        }
        // One animal adds no points, two add one, and three or more add two.
        score += Math.min(incident.getAnimalCount() - 1, 2);
        switch (incident.getEnvironmentalRisk()) {
            case "High": score += 2; break;
            case "Medium": score += 1; break;
            case "Low": break;
            default: throw new InvalidPriorityException("Unknown environmental risk.");
        }
        return score;
    }

    public PriorityLevel classify(int score) {
        if (score < 0 || score > 10) {
            throw new InvalidPriorityException("Score must be from 0 to 10.");
        }
        // Check the highest threshold first so each score has exactly one level.
        if (score >= 8) return PriorityLevel.CRITICAL;
        if (score >= 5) return PriorityLevel.HIGH;
        if (score >= 3) return PriorityLevel.MEDIUM;
        return PriorityLevel.LOW;
    }
}
