package com.starwars.galaxy.model;

import java.util.Set;

public class Messages {

    // Galactic message types
    public record CheckJediRankCommand(String sagaId, String jediId) {
    }

    public record JediRankEvent(String sagaId, String rank) {
    }

    public record CheckHolocronAccessLevelCommand(String sagaId, String holocronId) {
    }

    public record HolocronAccessLevelEvent(String sagaId, Set<String> accessLevels) {
    }

    public record ForceAccessDecisionEvent(
            String sagaId,
            String jediId,
            String holocronId,
            String rank,
            Set<String> accessLevels,
            boolean granted) {
    }
}
