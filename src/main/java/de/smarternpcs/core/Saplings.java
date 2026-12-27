package de.smarternpcs.core;

import java.util.Map;
import java.util.Optional;

/**
 * Welcher Setzling zu welchem Stamm gehört. Dunkeleiche und Blasseiche fehlen
 * bewusst, weil sie vier Setzlinge im Quadrat brauchen.
 */
public final class Saplings {
    private static final Map<String, String> BY_LOG = Map.of(
            "minecraft:oak_log", "minecraft:oak_sapling",
            "minecraft:spruce_log", "minecraft:spruce_sapling",
            "minecraft:birch_log", "minecraft:birch_sapling",
            "minecraft:jungle_log", "minecraft:jungle_sapling",
            "minecraft:acacia_log", "minecraft:acacia_sapling",
            "minecraft:cherry_log", "minecraft:cherry_sapling",
            "minecraft:mangrove_log", "minecraft:mangrove_propagule");

    private Saplings() {}

    public static Optional<String> forLog(String logId) {
        return Optional.ofNullable(BY_LOG.get(logId));
    }
}
