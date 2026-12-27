package de.smarternpcs.core;

import static org.junit.Assert.assertEquals;

import java.util.HashSet;
import org.junit.Test;

public class SettlerStateTest {
    @Test
    public void survivesSaveAndLoad() {
        SettlerState state = new SettlerState(new Pos(-5, 64, 7), new Pos(0, -60, 2));
        state.carried.put("minecraft:oak_log", 12);
        SettlerState loaded = SettlerState.decode(state.encode());
        assertEquals(state.home, loaded.home);
        assertEquals(state.storage, loaded.storage);
        assertEquals(state.carried, loaded.carried);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnknownFormat() {
        SettlerState.decode("99;x");
    }

    @Test
    public void scanCoversEveryColumnExactlyOnce() {
        ScanCursor cursor = new ScanCursor(4);
        var seen = new HashSet<String>();
        int[] column;
        int count = 0;
        while ((column = cursor.next()) != null) {
            seen.add(column[0] + "," + column[1]);
            count++;
        }
        assertEquals(81, count);
        assertEquals(81, seen.size());
    }
}
