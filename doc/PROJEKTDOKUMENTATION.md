# DemoDMS – Projektdokumentation

> **Mini-DMS (Dokumentenmanagementsystem)** angelehnt an die Architektur von [agorum core](https://www.agorum.com/)
> Erstellt am: 01.05.2026

---

## 1. Was wurde gemacht?

Basierend auf der Spezifikation (`spec_Für antigravity+Stufenplan.docx`) wurde das komplette Projekt-Setup für ein KI-gesteuertes DMS vorbereitet. Dazu gehört:

1. **AGENTs.md** – Definition des virtuellen Entwicklungsteams mit 4 spezialisierten KI-Agenten
2. **5 SKILL.md-Dateien** – Detaillierte Arbeitsanweisungen für jede Projektstufe
3. **Projektweite Regeln** – Architektur- und Sicherheitsvorgaben für alle Agenten
4. **Verzeichnisstruktur** – Alle Ordner gemäß Antigravity-Konventionen angelegt

> [!NOTE]
> API-Keys und Installation wurden übersprungen, da Antigravity bereits konfiguriert und lauffähig ist.

---

## 2. Verzeichnisstruktur

```
DemoDMS/
│
├── AGENTs.md                                ← Virtuelles Entwicklungsteam
├── doc/
│   └── PROJEKTDOKUMENTATION.md              ← Diese Datei
│
├── .agents/
│   ├── rules/
│   │   └── RULES.md                         ← Projektweite Architektur-Regeln
│   │
│   └── skills/
│       ├── build-mini-agorum/
│       │   └── SKILL.md                     ← Master-Skill (Orchestrierung)
│       │
│       ├── stufe-1-core/
│       │   └── SKILL.md                     ← Stufe 1: Datenfundament & ACL
│       │
│       ├── stufe-2-mcp/
│       │   └── SKILL.md                     ← Stufe 2: MCP-Server & RAG
│       │
│       ├── stufe-3-ui/
│       │   └── SKILL.md                     ← Stufe 3: Event-basiertes UI
│       │
│       └── stufe-4-automation/
│           └── SKILL.md                     ← Stufe 4: Hot Folders & Agenten
│
├── spec_Für antigravity+Stufenplan.docx     ← Originalspezifikation
└── spec_Für antigravity.docx                ← Originalspezifikation (Kopie)
```

---

## 3. Das Agenten-Team

In der Datei `AGENTs.md` sind 4 spezialisierte KI-Agenten definiert, die als virtuelles Entwicklungsteam zusammenarbeiten:

| Agent | Rolle | Hauptaufgaben |
|-------|-------|---------------|
| **@Architect-Agent** | Systemarchitekt & Sicherheitsexperte | Datenbankdesign, ACL-System, GoBD-Konformität, Architecture Decision Records |
| **@Backend-Agent** | Backend-Entwickler & API-Spezialist | REST-API, WebSocket-Endpunkte, WebDAV, Migrationen, Tests |
| **@Frontend-Agent** | Frontend-Entwickler (aguila-Konzept) | Event-basiertes UI, WebSocket-Kommunikation, Widget-Komponenten, serverseitiger State |
| **@AI-Orchestrator** | KI-Integrations-Spezialist | LLM-Anbindung, RAG-Pipeline, Zero Hallucination Risk, Hot-Folder-Agenten, Audit-Logging |

### Wichtigste Regeln für alle Agenten

- **ACL-Prüfung bei JEDEM API-Aufruf** – keine Ausnahmen
- **Keine Geschäftslogik in Controllern** – strikte Service-Layer-Architektur
- **Kein klassisches SPA** – gesamte UI-Logik verbleibt auf dem Server
- **Zero Hallucination Risk** – KI greift NUR auf berechtigte Dokumente zu

---

## 4. Der 4-Stufen-Plan

Das Projekt wird in 4 aufeinander aufbauenden Stufen realisiert. Jede Stufe hat einen eigenen Skill mit detaillierten Anweisungen.

### Stufe 1: Das Datenfundament & Rechtemanagement (Core-Basis)

```
Skill:    .agents/skills/stufe-1-core/SKILL.md
Agenten:  @Architect-Agent, @Backend-Agent
```

**Was wird gebaut:**

- **Technologie-Stack:** Node.js/TypeScript + PostgreSQL
- **Datenbankmodell** mit folgenden Tabellen:
  - `users` – Benutzer
  - `groups` – Benutzergruppen
  - `user_groups` – Zuordnung Benutzer ↔ Gruppen
  - `documents` – Dokumente (Metadaten + File-Storage)
  - `document_versions` – Versionierungshistorie
  - `folders` – Virtuelle Ordnerstruktur
  - `acl_entries` – Access Control Lists
- **ACL-System:** Middleware prüft bei jedem API-Aufruf Authentifizierung und Berechtigung. Berechtigungen werden über Ordnerstrukturen vererbt.
- **WebDAV-Schnittstelle:** Das System verhält sich wie ein Netzlaufwerk (PROPFIND, GET, PUT, DELETE, MKCOL, COPY, MOVE)
- **GoBD-Revisionssicherheit:** Markierte Dokumente können auf DB-Ebene nicht gelöscht/geändert werden (Database Constraints + Trigger)
- **REST-API:** Auth, Dokumente, Ordner, ACL, Users/Groups – alle Endpunkte ACL-geschützt

**Ergebnis:** Lauffähiges Backend, DB-Schema-Dokumentation, Swagger-API-Docs, Testprotokoll

---

### Stufe 2: Model Context Protocol (MCP) & Der "ALBERT"-Agent

```
Skill:    .agents/skills/stufe-2-mcp/SKILL.md
Agenten:  @AI-Orchestrator, @Backend-Agent
Abhängig: Stufe 1
```

**Was wird gebaut:**

- **MCP-Server:** Universeller Knotenpunkt für externe Tools (CRM, ERP, etc.) mit Plugin-System
- **RAG-Pipeline (Retrieval-Augmented Generation):**
  - Dokumente werden beim Upload automatisch text-extrahiert, in Chunks aufgeteilt und als Embeddings indexiert
  - Suchindex mit Elasticsearch, Meilisearch oder pgvector
- **Zero-Hallucination-Logik:**
  1. System ermittelt alle Dokument-IDs, für die der Nutzer ACL-Leserechte hat
  2. Suche erfolgt NUR in diesem gefilterten Index
  3. NUR berechtigte Dokumente werden als Kontext an das LLM übergeben
  4. Kein Fine-Tuning mit Unternehmensdaten – reine Runtime-Kontextübergabe
  5. Jede KI-Antwort enthält Quellenangaben
- **LLM-Agnostik:** Adapter-Pattern mit einheitlichem Interface – Modell per Config austauschbar
  - Adapter für: OpenAI (GPT-4), Anthropic (Claude), Lokale Modelle (Ollama/Gemma 4)

**Ergebnis:** MCP-Server, RAG-Pipeline, LLM-Adapter, Zero-Hallucination-Testprotokoll

---

### Stufe 3: Event-basiertes UI (Das "aguila"-Konzept)

```
Skill:    .agents/skills/stufe-3-ui/SKILL.md
Agenten:  @Frontend-Agent
Abhängig: Stufe 1, Stufe 2
```

**Was wird gebaut:**

- **Serverseitiges UI-Framework** – KEIN klassisches SPA:
  ```
  [Browser]  ←WebSocket→  [Server UI-Engine]
  Rendert HTML/CSS          Hält State im RAM
  Sendet Events             Berechnet UI-Updates
  Empfängt UI-Patches       Prüft ACL
  ```
- **Event-Driven Kommunikation:**
  - Jeder Klick/Eingabe → Event an Server (JSON über WebSocket)
  - Server verarbeitet → State-Update → DOM-Patch zurück an Client
- **10 Widget-Komponenten:**

  | Widget | Funktion |
  |--------|----------|
  | `textInput` | Texteingabe mit Server-Validierung |
  | `markdownEditor` | Markdown-Editor mit Live-Preview |
  | `tokenBox` | Autocomplete für Metadaten-Tags |
  | `fileUpload` | Upload mit Fortschrittsanzeige |
  | `documentViewer` | Vorschau (PDF, Bilder, Text) |
  | `folderTree` | Expandierbare Baumansicht |
  | `dataTable` | Sortierbare/filterbare Tabelle |
  | `searchBar` | Volltextsuche mit Vorschau |
  | `aclEditor` | Berechtigungsverwaltung |
  | `auditLog` | Audit-Log mit Filtern |

- **7 Hauptansichten:** Dashboard, Explorer, Dokumenten-Detail, Suche, KI-Assistent, Administration, Audit-Log
- **Ziel:** Minimaler Client-Code (< 50 KB JavaScript im Browser)

**Ergebnis:** UI-Framework, Widgets, Views, Performance-Bericht

---

### Stufe 4: Autonome Agenten & "Hot Folders" (Automatisierung)

```
Skill:    .agents/skills/stufe-4-automation/SKILL.md
Agenten:  @AI-Orchestrator, @Backend-Agent, @Architect-Agent
Abhängig: Stufe 1, Stufe 2, Stufe 3
```

**Was wird gebaut:**

- **Hot-Folder-Watchdog:** Service überwacht konfigurierte Verzeichnisse permanent (Filesystem-Events, kein Polling)
- **Asynchrone Event-Pipeline:**
  1. Datei wird in Hot Folder erkannt
  2. Datei wird in Verarbeitungsordner verschoben
  3. Event in Message Queue eingestellt
  4. Worker startet KI-Agenten-Pipeline
  5. Retry bei Fehlern (max. 3x, exponentielles Backoff)
  6. Dead-Letter-Queue für dauerhafte Fehler
- **KI-Agenten-Pipeline:**
  - **Schritt 1:** PDF-Text extrahieren (pdfjs, Tesseract OCR)
  - **Schritt 2:** Metadaten per LLM extrahieren (Lieferant, Betrag, Datum, etc.)
  - **Schritt 3:** Automatische Klassifizierung und Ablage in den richtigen Ordner
  - **Schritt 4:** Suchindex aktualisieren + Benachrichtigung
- **Audit-Log (Compliance):**
  - Jeder Schritt der Pipeline wird protokolliert
  - append-only (Logs dürfen NIEMALS gelöscht werden)
  - JSONB für extrahierte Metadaten, Fehler mit Stack-Trace

**Ergebnis:** Hot-Folder-Service, KI-Pipeline, Audit-Log, Verwaltungs-UI, Testprotokoll

---

## 5. Projektweite Regeln

In `.agents/rules/RULES.md` sind verbindliche Vorgaben für alle Agenten definiert:

| Bereich | Vorgabe |
|---------|---------|
| **Architektur** | Event-basiertes UI (kein SPA), strikte Service-Layer-Trennung |
| **Sicherheit** | ACL-First bei jedem Zugriff, GoBD auf DB-Ebene, Zero Hallucination |
| **Tech-Stack** | Node.js/TypeScript, PostgreSQL, WebSockets |
| **Code-Qualität** | TypeScript strict, ESLint+Prettier, JSDoc, 80% Test-Coverage, keine `any`-Types |
| **Fehler** | Strukturierte Error-Codes, keine generischen Fehlermeldungen |
| **Konfiguration** | Alles über .env/Config, keine hartcodierten Secrets |

---

## 6. Master-Skill (Orchestrierung)

Der Skill `build-mini-agorum` dient als übergeordneter Orchestrator. Er definiert:

- Die **Ausführungsreihenfolge** der 4 Stufen
- Die **Agentenzuordnung** pro Stufe
- Die **Startanweisung** für Antigravity:

> *"Führe die Architektur-Schritte aus dem Skill 'build-mini-agorum' der Reihe nach aus.
> Beginne mit Stufe 1, erstelle den Code und liefere mir nach jeder Stufe ein Artefakt zur Überprüfung."*

---

## 7. Nächste Schritte

1. **Stufe 1 starten** – den Skill `stufe-1-core` ausführen lassen
2. **Artefakte prüfen** – Backend, Datenbankschema und ACL-System reviewen
3. **Feedback geben** – Korrekturen direkt in Artefakte schreiben
4. **Weiter mit Stufe 2** – nach erfolgreicher Abnahme von Stufe 1

---

> **Hinweis:** Dieses Projekt nutzt Google Antigravity als "Mission Control" für autonome KI-Agenten.
> Die Agenten planen, coden, testen und liefern Artefakte – du steuerst und prüfst.
