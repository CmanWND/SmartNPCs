package de.smarternpcs.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Sucht natürlich gewachsene Bäume. Ein Stammverbund ohne natürliches Laub gilt als
 * Bauwerk und wird nie angerührt.
 */
public final class TreeFinder {
    public static final int MAX_LOGS = 48;
    public static final int MIN_NATURAL_LEAVES = 4;

    public record Tree(Pos base, String logId, List<Pos> logs) {}

    private final WorldPort world;

    public TreeFinder(WorldPort world) {
        this.world = world;
    }

    /** Der Baum, zu dem der Stamm an {@code start} gehört, falls es ein natürlicher ist. */
    public Optional<Tree> treeAt(Pos start) {
        String logId = world.logAt(start).orElse(null);
        if (logId == null) {
            return Optional.empty();
        }
        Set<Pos> seen = new HashSet<>();
        Set<Pos> leaves = new HashSet<>();
        List<Pos> logs = new ArrayList<>();
        ArrayDeque<Pos> open = new ArrayDeque<>();
        seen.add(start);
        open.add(start);
        while (!open.isEmpty()) {
            Pos current = open.poll();
            logs.add(current);
            if (logs.size() > MAX_LOGS) {
                return Optional.empty(); // zu groß: lieber stehen lassen
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Pos next = current.offset(dx, dy, dz);
                        if (!world.isLoaded(next)) {
                            return Optional.empty();
                        }
                        if (world.isNaturalLeaf(next)) {
                            leaves.add(next);
                        } else if (world.logAt(next).filter(logId::equals).isPresent() && seen.add(next)) {
                            open.add(next);
                        }
                    }
                }
            }
        }
        if (leaves.size() < MIN_NATURAL_LEAVES) {
            return Optional.empty();
        }
        logs.sort(Comparator.comparingInt(Pos::y).thenComparingInt(Pos::x).thenComparingInt(Pos::z));
        return Optional.of(new Tree(logs.get(0), logId, List.copyOf(logs)));
    }
}
