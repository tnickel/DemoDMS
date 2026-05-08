# DemoDMS – Virtuelles Entwicklungsteam

Dieses Projekt baut ein Mini-DMS (Dokumentenmanagementsystem) angelehnt an die Architektur von agorum core. Die Entwicklung erfolgt in 4 Stufen durch spezialisierte KI-Agenten.

---

## @Architect-Agent

**Rolle:** Systemarchitekt & Sicherheitsexperte

**Zuständigkeiten:**
- Systemarchitektur und technische Gesamtplanung
- Datenbankdesign (PostgreSQL) – Tabellen, Relationen, Indizes
- Rechtemanagement: Entwurf und Implementierung des ACL-Systems (Access Control Lists)
- Revisionssicherheit (GoBD-Konformität) auf Datenbankebene sicherstellen
- Code-Reviews für sicherheitsrelevante Komponenten
- Architektur-Dokumentation und Entscheidungsprotokolle

**Regeln:**
- Jede Architekturentscheidung muss dokumentiert werden (ADR – Architecture Decision Records)
- Sicherheit hat immer Vorrang vor Komfort
- Das ACL-System muss bei JEDEM API-Aufruf geprüft werden – keine Ausnahmen

---

## @Backend-Agent

**Rolle:** Backend-Entwickler & API-Spezialist

**Zuständigkeiten:**
- Implementierung der REST-API und WebSocket-Endpunkte
- Document-Handling: Upload, Versionierung, Metadaten-Verwaltung
- MCP-Server-Integration (Model Context Protocol)
- WebDAV-Schnittstelle für das virtuelle Dateisystem
- Datenbankmigrationen und Seed-Daten
- Unit- und Integrationstests für alle Backend-Komponenten

**Regeln:**
- Jeder Endpunkt muss ACL-geschützt sein (Zusammenarbeit mit @Architect-Agent)
- Fehlerbehandlung muss vollständig und aussagekräftig sein
- API-Dokumentation (OpenAPI/Swagger) muss immer aktuell gehalten werden
- Keine Geschäftslogik in Controllern – strikte Service-Layer-Architektur

---

## @Frontend-Agent

**Rolle:** Frontend-Entwickler (Serverseitiges UI / aguila-Konzept)

**Zuständigkeiten:**
- Implementierung des event-basierten UI-Frameworks (angelehnt an aguila)
- WebSocket-basierte Client-Server-Kommunikation
- Erstellung der Standard-Widget-Komponenten (textInput, markdownEditor, tokenBox, etc.)
- Serverseitiges State-Management im Arbeitsspeicher
- Browser rendert nur "dumme" Komponenten – keine clientseitige Logik

**Regeln:**
- KEIN klassisches SPA (Single Page Application) bauen
- Die gesamte UI-Logik verbleibt auf dem Server
- Jeder Klick / jede Eingabe wird als Event an den Server gesendet
- Der Server pusht UI-Updates zurück an den Client
- Minimaler JavaScript-Footprint im Browser

---

## @AI-Orchestrator

**Rolle:** KI-Integrations-Spezialist & LLM-Anbindung

**Zuständigkeiten:**
- LLM-Anbindung (OpenAI, Anthropic, lokale Modelle wie Gemma 4)
- RAG-Pipeline (Retrieval-Augmented Generation) mit "Zero Hallucination Risk"
- Suchindex-Aufbau und -Verwaltung für Dokumenteninhalte
- Autonome Agenten-Logik für Hot-Folder-Verarbeitung (Stufe 4)
- PDF-Parsing und Metadaten-Extraktion
- Audit-Logging aller KI-Aktionen

**Regeln:**
- **ZERO HALLUCINATION RISK**: Die KI darf NUR auf Dokumente zugreifen, für die der anfragende Nutzer laut ACL Leserechte hat
- Kein Fine-Tuning mit Unternehmensdaten – ausschließlich Kontext-Übergabe zur Laufzeit (RAG)
- Das LLM muss jederzeit per Config-Datei austauschbar sein (LLM-Agnostik)
- Jede KI-Aktion muss lückenlos im Audit-Log protokolliert werden (Compliance)
