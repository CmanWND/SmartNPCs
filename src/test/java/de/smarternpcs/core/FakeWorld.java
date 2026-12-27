package de.smarternpcs.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class FakeWorld implements WorldPort {
    final Map<Pos, String> logs = new HashMap<>();
    final Set<Pos> leaves = new HashSet<>();
    final Map<String, Integer> chest = new HashMap<>();
    final Map<Pos, String> planted = new HashMap<>();
    int capacity = 1000;
    Pos walkTarget;

    void tree(int x, int z, int height) {
        for (int y = 0; y < height; y++) {
            logs.put(new Pos(x, y, z), "minecraft:oak_log");
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                leaves.add(new Pos(x + dx, height, z + dz));
            }
        }
    }

    public boolean isLoaded(Pos pos) { return true; }
    public Optional<String> logAt(Pos pos) { return Optional.ofNullable(logs.get(pos)); }
    public boolean isNaturalLeaf(Pos pos) { return leaves.contains(pos); }
    public boolean breakLog(Pos pos) { return logs.remove(pos) != null; }
    public void walkTo(Pos pos) { walkTarget = pos; }

    public int deposit(Pos storage, String itemId, int count) {
        int used = chest.values().stream().mapToInt(Integer::intValue).sum();
        int accepted = Math.min(count, capacity - used);
        if (accepted > 0) {
            chest.merge(itemId, accepted, Integer::sum);
        }
        return Math.max(accepted, 0);
    }

    public boolean takeOne(Pos storage, String itemId) {
        if (chest.getOrDefault(itemId, 0) < 1) {
            return false;
        }
        chest.merge(itemId, -1, Integer::sum);
        return true;
    }

    public boolean plant(Pos pos, String saplingId) {
        planted.put(pos, saplingId);
        return true;
    }
}
