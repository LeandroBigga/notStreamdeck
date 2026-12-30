# StreamDeck Clone

Eine Windows-Anwendung mit JavaFX als konfigurierbares Stream Deck für Apps, Audio, Spotify und OBS. Die Anwendung kann mit einem Raspberry Pi Pico über eine zeilenbasierte USB-Seriell-Verbindung genutzt werden.

dies ist v1. V2 wird in kürze auch nachgetragen

## Funktionen

- 4×3-Button-Raster mit eigenen Icons und verschachtelten Ordnern
- Profile und Seiten mit jeweils eigener Button-Konfiguration
- Buttons per Drag-and-drop verschieben und tauschen
- Windows-Apps starten
- Aktive Windows-Audio-Sessions auswählen und deren Lautstärke über den Pico-Regler steuern
- MP3- und WAV-Dateien abspielen
- Spotify-Medientasten: Play/Pause, Weiter und Zurück
- OBS-Szenen über OBS WebSocket auswählen und wechseln
- Preset-Icons, eigene PNG-Dateien und aus EXE-Dateien extrahierte Icons

## Technologien

- Java 21 und Maven
- JavaFX 21 für Oberfläche und Soundwiedergabe
- Gson für die Deck-Konfiguration
- jSerialComm für die USB-Seriell-Kommunikation
- JNA für Windows-Medientasten und Fensterfunktionen
- OBS WebSocket Client für OBS-Szenen
- `AudioManagment.exe` für die Auflistung aktiver Audio-Sessions und Lautstärkeregelung

## Projektstruktur

```text
src/main/java/com/example/streamdeck/
├── StreamDeckApplication.java       # JavaFX-Anwendung, Oberfläche und Pico-Ereignisse
├── action/                     # Deck-Aktionen
├── model/                      # Buttons, Menüs, Profile und Seiten
├── service/                    # Persistenz, Navigation, Audio, OBS und Pico-Serial
├── ui/dialog/                  # Konfigurations- und Auswahlfenster
└── util/                       # Windows-Prozess- und Fensterfunktionen

src/main/resources/
├── native/AudioManagment.exe   # Audio-Hilfsprogramm
├── preset-icons/               # Mitgelieferte Icons
└── style.css                   # JavaFX-Styling
```

Die Oberfläche und die Navigation verwenden JavaFX. `MenuManager` verwaltet das aktive Profil, die aktive Seite und die Ordnernavigation. `MenuPersistence` konvertiert Deck-Einträge in ein Gson-kompatibles Datenformat. Aktionen implementieren `DeckItem`.

## Voraussetzungen und Start

- Windows 10 oder 11
- JDK 21
- Maven Wrapper (`mvnw.cmd` ist enthalten)

In PowerShell aus dem Projektverzeichnis:

```powershell
.\mvnw.cmd javafx:run
```

Die serielle Verbindung verwendet standardmäßig `COM3` mit 115200 Baud. Einen anderen Port kannst du in IntelliJ in den VM-Optionen der Run-Konfiguration als `-Dstreamdeck.serial.port=COM5` angeben. Für das Audio-Hilfsprogramm kann dort ebenfalls `-Dstreamdeck.audio.helper=C:\Tools\AudioManagment.exe` gesetzt werden.

Die Anwendung versucht, die Verbindung nach Unterbrechungen erneut aufzubauen. Der Pico muss Zeilen mit folgendem Format senden:

```text
SLIDER:0
SLIDER:72%
BUTTON:1_DOWN
BUTTON:1_UP
```

Sliderwerte liegen zwischen 0 und 100. Button-IDs liegen zwischen 1 und 12. Das Projekt enthält keine Pico-Firmware.

## Speicherung

- Profile, Seiten, Menüs und Aktionen werden in `menu.json` im aktuellen Arbeitsverzeichnis gespeichert.
- Ein Menü im älteren `menu.json`-Format wird beim Laden als `Standard`-Profil mit `Seite 1` übernommen.
- OBS-Verbindungsdaten liegen in `%USERPROFILE%\.streamdeck-app\obs-config.properties`.
- Eigene und kopierte Preset-Icons werden im Arbeitsverzeichnis unter `icons/` abgelegt.

## Audio-Hilfsprogramm

Die Anwendung sucht `AudioManagment.exe` neben den Laufzeitdateien und in den Maven-Ressourcen. Falls ein eigener Pfad benötigt wird, kann er über die JVM-Property `streamdeck.audio.helper` gesetzt werden.

Der Pico-Regler steuert die zuletzt über eine „App Lautstärke“-Action ausgewählte Audio-Session. Ohne ausgewählte Session wird keine Lautstärke geändert.

## Entwicklung

Kompilieren und vorhandene Tests ausführen:

```powershell
.\mvnw.cmd test
```

Derzeit enthält das Projekt keine automatisierten Tests; Maven kompiliert den Code und meldet `No tests to run`.

## Bekannte Grenzen

- Die Anwendung und Audio-Hilfsprogramme sind Windows-spezifisch.
- Profile und Seiten können angelegt und ausgewählt werden; Umbenennen und Löschen sind nicht implementiert.
- `VolumeAction` ist ein Platzhalter. Die Lautstärkeregelung erfolgt derzeit über den Pico-Slider und die ausgewählte Audio-Session.
- Ein Pico-Port wird per JVM-Property konfiguriert; eine automatische Geräteerkennung gibt es nicht.
