# Rejamus Kit Preview

Client-seitiger Fabric-Mod für **Minecraft 1.21.11**.

## Was er kann

1. Inventar füllen (Rüstung, Offhand, Hotbar, alles) und mit **K** das Kit-Menü öffnen.
2. Name eingeben, **Inventar speichern** klicken. Das Kit merkt sich jeden Slot samt Enchantments.
3. Kit im Menü anklicken, um die Vorschau für dieses Kit an- oder auszuschalten.
4. Öffnest du später dein Inventar (oder eine Kiste), siehst du:
   - **grün**: Slot enthält etwas, das das Kit braucht
   - **rot**: das fehlt noch, mit Geister-Item an der richtigen Stelle
   - rechts daneben die Liste **Fehlt: <Kit>** mit Item, Anzahl und Enchantments

Items zählen als vorhanden, wenn Item-Typ, Enchantments (auch Bücher) und Trank-Effekt passen.
Haltbarkeit ist egal. Liegt ein Item im falschen Slot, zählt es trotzdem als vorhanden.
Items auf dem Mauszeiger zählen ebenfalls mit.

Die Kits liegen in `config/rejamus_kit_preview.json`. Die Taste ist unter Steuerung änderbar.

## Bauen mit GitHub

1. Neues Repository auf GitHub anlegen und diesen Ordner hochladen (`git init`, `git add .`, `git commit`, `git push`).
2. Reiter **Actions**: der Workflow `build` läuft automatisch. Am Ende unter **Artifacts** die JAR herunterladen
   (die ohne `-sources` im Namen).
3. Für ein Release: Tag setzen (`git tag v1.0.0 && git push --tags`), dann hängt die JAR automatisch am Release.

## Installieren

Fabric Loader (0.18.1 oder neuer) und Fabric API für 1.21.11 installieren, die JAR in den `mods`-Ordner legen.

## Lokal bauen

`./gradlew build`, die JAR liegt danach in `build/libs/`.
