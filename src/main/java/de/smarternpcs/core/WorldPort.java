package de.smarternpcs.core;

import java.util.Optional;

/** Alles, was ein Arbeiter von der Welt braucht. In Tests durch eine Fake-Welt ersetzt. */
public interface WorldPort {
    boolean isLoaded(Pos pos);

    /** Block-ID des Stamms an dieser Position, falls dort ein Stamm liegt. */
    Optional<String> logAt(Pos pos);

    /** Laub, das gewachsen ist (nicht von einem Spieler platziert). */
    boolean isNaturalLeaf(Pos pos);

    /** Entfernt den Stamm. false, wenn dort keiner (mehr) ist. */
    boolean breakLog(Pos pos);

    void walkTo(Pos pos);

    /** Legt Items ins Lager und gibt zurück, wie viele hineingepasst haben. */
    int deposit(Pos storage, String itemId, int count);

    /** Entnimmt genau ein Item aus dem Lager. */
    boolean takeOne(Pos storage, String itemId);

    /** Pflanzt den Setzling, wenn der Untergrund passt. */
    boolean plant(Pos pos, String saplingId);
}
