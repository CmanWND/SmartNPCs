package de.smarternpcs.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class LumberjackBrainTest {
    private final Pos home = new Pos(0, 0, 0);
    private final Pos chest = new Pos(1, 0, 0);

    /** Lässt das Gehirn arbeiten; der "NPC" ist nach jedem Laufbefehl sofort am Ziel. */
    private static Pos run(LumberjackBrain brain, FakeWorld world, Pos self, int steps) {
        for (int i = 0; i < steps; i++) {
            brain.step(self, world);
            if (world.walkTarget != null) {
                self = world.walkTarget;
                world.walkTarget = null;
            }
        }
        return self;
    }

    @Test
    public void fellsTreeDeliversAndReplants() {
        FakeWorld world = new FakeWorld();
        world.tree(10, 10, 5);
        world.chest.put("minecraft:oak_sapling", 2);
        SettlerState state = new SettlerState(home, chest);
        Set<Pos> claims = new HashSet<>();

        run(new LumberjackBrain(state, claims), world, home, 400);

        assertTrue(world.logs.isEmpty());
        assertEquals(Integer.valueOf(5), world.chest.get("minecraft:oak_log"));
        assertEquals(Integer.valueOf(1), world.chest.get("minecraft:oak_sapling"));
        assertEquals("minecraft:oak_sapling", world.planted.get(new Pos(10, 0, 10)));
        assertEquals(0, state.carriedTotal());
        assertTrue(claims.isEmpty());
    }

    @Test
    public void neverTouchesLogsWithoutNaturalLeaves() {
        FakeWorld world = new FakeWorld();
        for (int y = 0; y < 4; y++) {
            world.logs.put(new Pos(5, y, 5), "minecraft:oak_log");
        }
        run(new LumberjackBrain(new SettlerState(home, chest), new HashSet<>()), world, home, 400);
        assertEquals(4, world.logs.size());
    }

    @Test
    public void keepsItemsWhenStorageIsFull() {
        FakeWorld world = new FakeWorld();
        world.tree(10, 10, 5);
        world.capacity = 2;
        SettlerState state = new SettlerState(home, chest);
        LumberjackBrain brain = new LumberjackBrain(state, new HashSet<>());

        run(brain, world, home, 400);

        assertEquals(3, state.carriedTotal());
        assertEquals(LumberjackBrain.Activity.STORAGE_FULL, brain.activity());
    }

    @Test
    public void twoWorkersNeverShareATree() {
        FakeWorld world = new FakeWorld();
        world.tree(10, 10, 5);
        Set<Pos> claims = new HashSet<>();
        LumberjackBrain first = new LumberjackBrain(new SettlerState(home, chest), claims);
        LumberjackBrain second = new LumberjackBrain(new SettlerState(home, chest), claims);
        for (int i = 0; i < 40; i++) {
            first.step(home, world);
            second.step(home, world);
        }
        assertEquals(LumberjackBrain.Activity.WALKING_TO_TREE, first.activity());
        assertEquals(LumberjackBrain.Activity.SEARCHING, second.activity());
    }

    @Test
    public void givesUpOnUnreachableTreeAndReleasesIt() {
        FakeWorld world = new FakeWorld();
        world.tree(10, 10, 5);
        Set<Pos> claims = new HashSet<>();
        LumberjackBrain brain = new LumberjackBrain(new SettlerState(home, chest), claims);
        for (int i = 0; i < 90; i++) {
            brain.step(home, world); // NPC bewegt sich nie
        }
        assertTrue(claims.isEmpty());
        assertEquals(5, world.logs.size());
    }
}
