# SmarterNPCs 0.1.0

Minecraft 26.4.1, NeoForge 26.4.1.7-beta, Java 25.

## Bauen
- Lokal: `./gradlew build` (braucht JDK 25). Die JAR liegt danach in `build/libs/`.
- Ohne eigenes Setup: Projekt in ein GitHub-Repository hochladen. Unter "Actions" wird die JAR gebaut und als Artefakt angeboten.

## Status
| Bereich | Stand |
|---|---|
| Logik in `core/` (Baumerkennung, Holzfäller-Ablauf, Speicherformat) | kompiliert, 8 Tests bestanden (JDK 21) |
| Minecraft-Anbindung in `minecraft/` | implementiert, **nicht kompiliert** |
| Im Spiel | **nicht getestet** |

Die Anbindung konnte nicht kompiliert werden, weil die Minecraft- und NeoForge-Downloadserver
in der Entwicklungsumgebung gesperrt waren. Die verwendeten NeoForge-Events existieren in den
NeoForge-Quellen (Branch 26.4.x). Ein Teil der reinen Minecraft-Methoden (Laufziel, Blockzugriffe,
Container) ist nicht gegen 26.4.1 geprüft. Beim ersten Build sind Compilerfehler möglich.

## Test im Spiel (TESTING)
1. Truhe neben einen Dorfbewohner stellen, natürliche Bäume im Umkreis von 24 Blöcken.
2. Mit Axt in der Hand schleichen und den Dorfbewohner rechtsklicken.
3. Erwartet: Er geht zu einem Baum, fällt ihn und legt die Stämme in die Truhe.
4. Mit leerer Hand schleichend rechtsklicken: er nennt seinen Status.
5. Setzlinge in die Truhe legen: er pflanzt nach.
6. Welt speichern, neu laden: er arbeitet weiter.
7. Ein Haus aus Stämmen ohne Laub darf nicht angerührt werden.

## Bekannte Grenzen
- Er fällt den ganzen Stamm vom Boden aus, ohne Werkzeugverschleiß.
- Dunkeleiche und Blasseiche werden nicht nachgepflanzt.
- Bei Doppeltruhen wird nur eine Hälfte genutzt.
- Jeder Spieler kann Dorfbewohner anstellen (noch keine Rechteprüfung).
- Ein Baum mit natürlichem Laub direkt an einem Holzhaus aus derselben Holzart kann Balken mitreißen.

## Entscheidungen
- Vorhandene Dorfbewohner statt eigener Entity: weniger Code, der sich mit Versionen ändert.
- NPC-Logik ohne Minecraft-Abhängigkeit hinter `WorldPort`, damit sie automatisch testbar ist.
- Stämme ohne natürliches Laub gelten als Bauwerk. Nachpflanzen verbraucht echte Setzlinge.

## Roadmap
1. Erster Build und Spieltest, Fehler beheben
2. Farmer
3. Gemeinsames Dorflager mit Reservierungen und Aufträgen
4. Miner
5. Baumeister mit Bauplänen
6. Wachen, Begleiter, Dialoge
7. Guide-Book und Oberflächen
