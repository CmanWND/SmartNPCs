package de.smarternpcs.core;

import java.util.ArrayDeque;
import java.util.Set;

/**
 * Zustandsmaschine des Holzfällers: suchen, hingehen, Stamm für Stamm fällen,
 * zum Lager bringen, nachpflanzen. {@link #step} wird in festen Abständen aufgerufen.
 */
public final class LumberjackBrain {
    public enum Activity { SEARCHING, WALKING_TO_TREE, CHOPPING, RETURNING, STORAGE_FULL }

    public static final int WORK_RADIUS = 24;
    public static final int CARRY_LIMIT = 32;
    static final int COLUMNS_PER_STEP = 24;
    static final int WALK_TIMEOUT_STEPS = 60;
    static final int REACH_HORIZONTAL_SQUARED = 9;

    private final SettlerState state;
    private final Set<Pos> claims;
    private final ScanCursor cursor = new ScanCursor(WORK_RADIUS);
    private final ArrayDeque<Pos> remaining = new ArrayDeque<>();
    private final Set<Pos> unreachable = new java.util.HashSet<>();
    private TreeFinder.Tree tree;
    private Activity activity = Activity.SEARCHING;
    private int walkSteps;

    /** @param claims von allen Holzfällern geteilte Menge belegter Bäume */
    public LumberjackBrain(SettlerState state, Set<Pos> claims) {
        this.state = state;
        this.claims = claims;
    }

    public Activity activity() {
        return activity;
    }

    public void step(Pos self, WorldPort world) {
        if (tree == null && (state.carriedTotal() >= CARRY_LIMIT
                || activity == Activity.RETURNING || activity == Activity.STORAGE_FULL)) {
            deliver(self, world);
        } else if (tree == null) {
            search(world);
        } else {
            fell(self, world);
        }
    }

    /** Gibt den belegten Baum frei, z. B. wenn der NPC stirbt oder entladen wird. */
    public void release() {
        if (tree != null) {
            claims.remove(tree.base());
            tree = null;
            remaining.clear();
        }
    }

    private void search(WorldPort world) {
        activity = Activity.SEARCHING;
        TreeFinder finder = new TreeFinder(world);
        for (int i = 0; i < COLUMNS_PER_STEP; i++) {
            int[] column = cursor.next();
            if (column == null) {
                unreachable.clear();
                if (state.carriedTotal() > 0) {
                    activity = Activity.RETURNING; // nichts mehr zu fällen: Rest abliefern
                }
                return;
            }
            for (int dy = -3; dy <= 6; dy++) {
                Pos pos = state.home.offset(column[0], dy, column[1]);
                if (!world.isLoaded(pos) || world.logAt(pos).isEmpty()) {
                    continue;
                }
                var found = finder.treeAt(pos);
                if (found.isPresent() && !unreachable.contains(found.get().base()) && claims.add(found.get().base())) {
                    tree = found.get();
                    remaining.addAll(tree.logs());
                    walkSteps = 0;
                    activity = Activity.WALKING_TO_TREE;
                    return;
                }
                break;
            }
        }
    }

    private void fell(Pos self, WorldPort world) {
        if (!inReach(self, tree.base())) {
            activity = Activity.WALKING_TO_TREE;
            if (++walkSteps > WALK_TIMEOUT_STEPS) {
                unreachable.add(tree.base());
                release();
                activity = Activity.SEARCHING;
            } else {
                world.walkTo(tree.base());
            }
            return;
        }
        activity = Activity.CHOPPING;
        Pos log = remaining.poll();
        if (log != null && world.breakLog(log)) {
            state.carried.merge(tree.logId(), 1, Integer::sum);
        }
        if (remaining.isEmpty()) {
            replant(world);
            release();
            activity = state.carriedTotal() >= CARRY_LIMIT ? Activity.RETURNING : Activity.SEARCHING;
        }
    }

    private void replant(WorldPort world) {
        String sapling = Saplings.forLog(tree.logId()).orElse(null);
        if (sapling == null) {
            return;
        }
        // Echte Ressource: ein Setzling muss im Lager liegen.
        if (world.takeOne(state.storage, sapling) && !world.plant(tree.base(), sapling)) {
            state.carried.merge(sapling, 1, Integer::sum);
        }
    }

    private void deliver(Pos self, WorldPort world) {
        if (!inReach(self, state.storage)) {
            activity = Activity.RETURNING;
            world.walkTo(state.storage);
            return;
        }
        state.carried.replaceAll((item, count) -> count - world.deposit(state.storage, item, count));
        state.carried.values().removeIf(count -> count <= 0);
        activity = state.carried.isEmpty() ? Activity.SEARCHING : Activity.STORAGE_FULL;
    }

    private static boolean inReach(Pos self, Pos target) {
        long dx = self.x() - target.x(), dz = self.z() - target.z();
        return dx * dx + dz * dz <= REACH_HORIZONTAL_SQUARED && Math.abs(self.y() - target.y()) <= 3;
    }
}
