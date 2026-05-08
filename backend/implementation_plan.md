# Ziel: Dynamische KI-Klassifizierung und Regeleditor

Implementierung der Rule Engine für das automatische Einsortieren von Dokumenten basierend auf KI-extrahierter Metadaten, inklusive eines komfortablen, serverseitig-gerenderten (Aguila) Benutzerinterfaces.

## User Review Required

> [!IMPORTANT]
> Bitte überprüfe das vorgeschlagene Konzept für die Regelevaluierung. Reicht ein einfaches "Wenn-Dann" Format aus? (Z.B. `WENN metadaten_feld GLEICH wert DANN in_ordner_verschieben`).

## Proposed Changes

### 1. Datenstruktur der Regeln (Backend)
Die Tabelle `hot_folders` besitzt bereits ein JSONB-Feld `rules`. Wir standardisieren das Schema darauf, Listen von Regeln aufzunehmen:
```json
{
  "rules": [
    {
      "metadataKey": "dokumenten_typ",
      "operator": "EQUALS", // oder "CONTAINS", "STARTS_WITH"
      "value": "Rechnung",
      "targetFolderId": "uuid-des-ziel-ordners"
    }
  ]
}
```

---

### 2. Rule Engine Implementierung (`AgentProcessingService.java`)
#### [MODIFY] [AgentProcessingService.java](file:///d:/AntiGravitySoftware/GitWorkspace/DemoDMS/backend/src/main/java/com/demodms/service/automation/AgentProcessingService.java)
- Nach dem LLM-Aufruf wird die `rules`-Map des Hot-Folders geparst.
- Die extrahierten Metadaten (`Map<String, Object> metadata`) werden gegen jede Regel geprüft.
- Trifft die Bedingung einer Regel zu, überschreibt die Engine den initialen `targetFolderId` des Dokuments mit dem `targetFolderId` aus der Regel.
- Ggf. Fallback auf den Standardordner des Hot-Folders, wenn keine Regel greift.

---

### 3. Erweiterung des UIs (`HotFolderConfigView.java` & neue Komponenten)

#### [MODIFY] [HotFolderConfigView.java](file:///d:/AntiGravitySoftware/GitWorkspace/DemoDMS/backend/src/main/java/com/demodms/ui/views/automation/HotFolderConfigView.java)
- In der Datentabelle (`DataTable`) fügen wir eine Aktionsspalte ("Bearbeiten") hinzu.
- Beim Klick auf "Bearbeiten" wird die Listenansicht ausgeblendet und eine Detailansicht (Rule-Editor) eingeblendet.

#### [NEW] `HotFolderDetailView.java` (oder Integration als Widget)
- Bietet ein Formular zum Editieren des Hot-Folders.
- **Komfortables UI für Regeln:**
  - Dropdown für existierende Ordner (`FolderRepository` wird abgefragt).
  - Text-Eingabefeld für den "Metadaten-Schlüssel" (z.B. `dokumenten_typ`).
  - Dropdown für den Operator (`==`, `enthält`).
  - Text-Eingabefeld für den erwarteten Wert (z.B. `Rechnung`).
  - "Regel hinzufügen" & "Regel löschen" Buttons (Server-Driven UI-Updates).
  - Speichern-Button überschreibt die `rules`-Map des Hot-Folders und speichert in der DB.

---

### 4. Notwendige Aguila UI Widget-Updates
Damit das Formular komfortabel nutzbar ist, benötigen wir ggf. ein neues "SelectBox" Widget oder wir nutzen einfache Textfelder. Da es ein "komfortables Benutzerinterface" werden soll, implementiere ich ein Dropdown-Widget (`SelectBox.java` & Frontend-Erweiterung) für die Ordnerauswahl, sofern noch nicht vorhanden.

#### [NEW] [SelectBox.java](file:///d:/AntiGravitySoftware/GitWorkspace/DemoDMS/backend/src/main/java/com/demodms/ui/widgets/SelectBox.java)
- Neues Aguila-Widget für `<select>` Dropdowns, damit der Nutzer Ziel-Ordner komfortabel per Name aus einer Liste wählen kann.

#### [MODIFY] [aguila-client.js](file:///d:/AntiGravitySoftware/GitWorkspace/DemoDMS/backend/src/main/resources/static/aguila-client.js)
- Erweiterung des Client-Scripts, um `change`-Events des neuen SelectBox-Widgets an den Server zu funken.

## Verification Plan

### Manuelle Tests
1. Neues HotFolder-Regelwerk über das UI anlegen: `WENN kategorie == Rechnung DANN Ordner: Rechnungen`.
2. Eine Dummy-Rechnung via Kommandozeile in das physische HotFolder-Verzeichnis kopieren.
3. Den Audit-Log prüfen, ob die KI "kategorie: Rechnung" extrahiert hat.
4. Prüfen, ob das Dokument korrekt dem Ordner "Rechnungen" zugewiesen wurde und ob die ACL-Rechte greifen.
