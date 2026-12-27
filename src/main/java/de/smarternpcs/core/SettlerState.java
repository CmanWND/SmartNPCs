package de.smarternpcs.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** Persistenter Zustand eines Holzfällers, als versionierter Text gespeichert. */
public final class SettlerState {
    public final Pos home;
    public final Pos storage;
    /** Item-ID -> Anzahl, die der NPC gerade trägt. */
    public final Map<String, Integer> carried = new LinkedHashMap<>();

    public SettlerState(Pos home, Pos storage) {
        this.home = home;
        this.storage = storage;
    }

    public int carriedTotal() {
        return carried.values().stream().mapToInt(Integer::intValue).sum();
    }

    public String encode() {
        StringBuilder out = new StringBuilder("1;").append(encode(home)).append(';').append(encode(storage)).append(';');
        carried.forEach((item, count) -> out.append(item).append('=').append(count).append(','));
        return out.toString();
    }

    public static SettlerState decode(String text) {
        String[] parts = text.split(";", -1);
        if (parts.length != 4 || !parts[0].equals("1")) {
            throw new IllegalArgumentException("Unbekanntes Speicherformat: " + text);
        }
        SettlerState state = new SettlerState(decodePos(parts[1]), decodePos(parts[2]));
        for (String entry : parts[3].split(",")) {
            if (!entry.isEmpty()) {
                String[] pair = entry.split("=");
                state.carried.put(pair[0], Integer.parseInt(pair[1]));
            }
        }
        return state;
    }

    private static String encode(Pos p) {
        return p.x() + " " + p.y() + " " + p.z();
    }

    private static Pos decodePos(String text) {
        String[] c = text.split(" ");
        return new Pos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
    }
}
