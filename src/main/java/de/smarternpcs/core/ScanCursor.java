package de.smarternpcs.core;

/**
 * Durchsucht einen Arbeitsbereich in kleinen Portionen, damit nie ein großer
 * Block-Scan in einem einzigen Tick läuft. Spiralförmig von innen nach außen.
 */
public final class ScanCursor {
    private final int radius;
    private int ring;
    private int index;

    public ScanCursor(int radius) {
        this.radius = radius;
    }

    /** Nächste Spalte relativ zur Mitte, oder null am Ende eines Durchlaufs (beginnt dann neu). */
    public int[] next() {
        if (ring > radius) {
            ring = 0;
            index = 0;
            return null;
        }
        int[] result;
        if (ring == 0) {
            result = new int[] {0, 0};
            ring = 1;
        } else {
            int side = ring * 2;
            int step = index % side;
            result = switch (index / side) {
                case 0 -> new int[] {-ring + step, -ring};
                case 1 -> new int[] {ring, -ring + step};
                case 2 -> new int[] {ring - step, ring};
                default -> new int[] {-ring, ring - step};
            };
            if (++index == side * 4) {
                index = 0;
                ring++;
            }
        }
        return result;
    }
}
