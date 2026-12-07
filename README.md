# Beatz of Melody — Control Center Android App

Die offizielle, native Android-App für das **Beatz of Melody Control Center** (`https://beatz-of-melody.de/admin/`) — mit **1:1 Funktionsumfang** des Web-Control-Centers, gebaut mit **Kotlin**, **Jetpack Compose** und **Material 3** im kosmischen Dark-Glass-Design.

## Funktionsumfang (1:1 Web-Control-Center)

### Authentifizierung & Sicherheit
- Login für **Administrator-Konten** und berechtigte **Teamkonten**
- **Angemeldet bleiben** (verschlüsselte Cookie-Persistenz via Android Keystore AES-256-GCM + serverseitige rotierende Remember-Me-Tokens)
- Automatischer CSRF-Schutz & Rollen-/Rechte-Prüfung wie im Web-Control-Center

### Workspace
1. **Dashboard** — Aktuelle Live-Hörerzahl (Auto-Refresh alle 15 Sekunden), vollständige Bewerbungsübersicht (Gesamt, Neu, In Prüfung, Rückfragen, Angenommen, Abgelehnt, Mir zugewiesen, Nicht zugewiesen) & Schnellzugriff auf alle freigegebenen Bereiche
2. **Sendeplan** — Sendungen anlegen (inkl. Mehrfach-Datumsauswahl bis zu 31 Terminen & Sendungen über Mitternacht), bearbeiten, aktivieren/deaktivieren, Musikwunsch-Schalter & Löschen
3. **Studio** — Automatische Sendungserkennung (aktuell & als Nächstes), Live-Status (`LIVE` / `OFF AIR`), Musikwünsche für die eigene Sendung pausieren/freigeben, Musikwunsch-Zentrale (Auto-Refresh alle 12 Sekunden, Annehmen & Löschen) und Hörer-Chat-Moderation (Ausblenden, Wieder einblenden & Löschen)
4. **Team** — Öffentliche Teamprofile verwalten (normale Teammitglieder mit Konto sowie Kinder-Moderatoren mit verantwortlichem Konto), Mehrfach-Rollenauswahl, Profilfoto-Upload aus der Galerie/Dateien (EXIF-bereinigt), Sichtbarkeit umschalten & Löschen
5. **Bewerbungen** — Suche & Statusfilter mit Zählern, vollständige Bewerbungsdetails inkl. Erziehungsberechtigten-Daten, Statusänderung inkl. automatischem E-Mail-Versand, Bearbeiter-Zuweisung, Statushistorie, interne Teamnotizen (hinzufügen, bearbeiten, löschen) & Bewerbung löschen

### System
6. **Passwort ändern** — Eigenes Konto-Passwort sicher ändern (mind. 12 Zeichen, max. 72 Bytes)
7. **Benutzerverwaltung** — Teamkonten anlegen, bearbeiten (Name, E-Mail, Status, Passwort, Rollen), Schutz geschützter Rollen & Löschen
8. **Rechteverwaltung** — Rollenberechtigungen konfigurieren inkl. Super-Admin-Schutzregeln für `radio_inhaber` und kritische Systemrechte
9. **Einstellungen & Wartungsmodus** — Wartungsmodus für die öffentliche Website aktivieren/deaktivieren, Besuchernachricht bearbeiten (Super-Admin) & Übersicht der Kontosicherheit
10. **Datenbank** — Schreibgeschützte Tabellen- und Datensatzansicht (50 Einträge/Seite, maskierte Sensitivfelder), SQL-Backup erstellen, gespeicherte Backups herunterladen & löschen sowie vollständige Datenbank-Wiederherstellung per `.sql`-Upload oder gespeichertem Server-Backup inkl. automatischem Sicherheitsbackup (Super-Admin)
11. **Audit-Log** — Durchsuchbares Sicherheitsprotokoll der letzten 500 Control-Center-Aktivitäten (Super-Admin)

## Tech-Stack

- **Sprache:** Kotlin 2.4
- **UI:** Jetpack Compose + Material 3 (Edge-to-Edge, Dark Cosmic Glass Theme)
- **Netzwerk:** OkHttp 4 + Keystore-verschlüsselter PersistentCookieJar + Kotlinx Serialization
- **Bilder:** Coil Compose
- **Min SDK:** Android 13 (API 33) · **Target & Compile SDK:** Android 17 (API 37)

## Lokal bauen

```bash
./gradlew assembleDebug
```
Ausgabe: `app/build/outputs/apk/debug/app-debug.apk`

Für signierte Release-Builds (`./gradlew assembleRelease bundleRelease`) die gleichen Signing-Secrets / `keystore.properties` wie in `beatz-of-melody-android` verwenden.
