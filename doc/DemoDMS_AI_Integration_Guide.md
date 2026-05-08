# DemoDMS - KI Integrations- & Architektur-Dokumentation

Dieses Dokument richtet sich an KI-Agenten und Entwickler, die das DemoDMS-System verstehen, in eine Homepage einbinden oder erweitern möchten. Das Projekt ist ein "Mini-DMS" (Dokumentenmanagementsystem), inspiriert von der Architektur von agorum core, entwickelt in vier spezialisierten Stufen.

## 1. Systemübersicht & Tech-Stack

- **Backend:** Java 21, Spring Boot 3.3.5
- **Datenbank:** PostgreSQL 16 (inklusive `pgvector` für KI/RAG)
- **Migration:** Flyway (Datenbank-Versionierung)
- **Sicherheit:** JWT-Authentifizierung, striktes tabellenübergreifendes ACL (Access Control List)
- **Frontend/UI:** Eigenes "aguila-ähnliches" event-basiertes UI-Framework (Thymeleaf, WebSockets, minimale Vanilla-JS-Client-Logik)
- **KI/AI:** Spring AI mit OpenRouter-Anbindung, RAG-Pipeline (Retrieval-Augmented Generation)
- **Automatisierung:** Java NIO File-Watchdog (Hot-Folders), asynchrone Agenten-Pipeline mit `@Retryable`

## 2. Architektur-Komponenten (Die 4 Stufen)

### Stufe 1: Core (Fundament)
- **Revisionssichere Ablage:** Dokumente werden physisch auf dem Dateisystem unter `storage/` gespeichert (Pfade werden aus SHA-256 Hashes generiert, z.B. `storage/a1/b2/a1b2c3...txt`).
- **ACL (Access Control Lists):** Das System regelt Zugriffe über die `acl_permissions` Tabelle. Jeder Zugriff (Ordner auflisten, Dokument lesen, Suche) **muss** im Service-Layer über den `AclService` autorisiert werden. Es gibt keine direkten Queries auf Dokumente, die das ACL umgehen.
- **Wichtige Klassen:** `DocumentService`, `FolderService`, `AclService`, `StorageService`.

### Stufe 2: KI & RAG Hub
- **Zero Hallucination Risk:** Die RAG-Pipeline stellt sicher, dass die KI nur auf Dokumente zugreift, für die der anfragende Nutzer über ACL Leserechte (`READ`) hat.
- **pgvector:** Dokumenttexte werden mittels Apache Tika extrahiert, vektorisiert (`PgVectorStore` von Spring AI) und in der Datenbank gespeichert.
- **Wichtige Klassen:** `DynamicAiProvider`, `DocumentParserService`, `AgentProcessingService`.

### Stufe 3: Das Aguila UI-Framework
- **Konzept:** Der Client (Browser) ist komplett "dumm". Er lädt nur HTML/CSS und eine winzige JS-Datei (`ui-engine.js`), die eine WebSocket-Verbindung zum Server öffnet.
- **Event-Loop:** Jeder Klick auf ein Element mit dem Attribut `data-widget-id` sendet ein Event (`{"eventType":"click", "widgetId":"..."}`) an den Server. Der Server aktualisiert den State und sendet DOM-Mutationen zurück.
- **Wichtige Klassen:** `UiEngineWebSocketHandler`, `UiSession`, Thymeleaf-Templates (`widgets.html`, `index.html`).

### Stufe 4: Autonome Agenten & Hot-Folders
- **Watchdog:** Der `HotFolderWatchdogService` überwacht konfigurierte Verzeichnisse des Betriebssystems.
- **Pipeline:** Eingehende Dateien werden sofort im Hintergrund durch KI-Agenten analysiert. Der Workflow lautet: Text extrahieren -> LLM befragen (Metadaten-JSON) -> als "Rechnung" oder "Vertrag" klassifizieren -> ins DMS importieren.
- **Compliance:** Jeder Einzelschritt der Agenten wird als Append-Only-Log in der Tabelle `agent_audit_log` per Transaktions-Isolierung (`REQUIRES_NEW`) manipulationssicher mitgeschrieben.
- **Wichtige Klassen:** `AgentProcessingService`, `HotFolderWatchdogService`, `AgentAuditService`.

## 3. Integration in eine Homepage / Externe API-Nutzung

Wenn eine andere KI das DMS in ein Portal integrieren soll, gibt es zwei Wege:

### Weg A: REST API (Klassisch)
Das System stellt REST-Controller unter `/api/v1/` bereit.
- Authentifizierung erfolgt per JWT.
- Login-Endpoint: `POST /api/v1/auth/login` (Body: `{"username":"admin", "password":"..."}`) liefert den Bearer-Token.
- Jede weitere Anfrage muss den Header `Authorization: Bearer <token>` enthalten.
- Eignet sich ideal für klassische Web-Frontends (React, Vue, Angular) oder Fremdsysteme.

### Weg B: Aguila WebSocket UI (Eingebettet)
Um die performante, integrierte Oberfläche zu nutzen, kann das System per `<iframe>` in eine Homepage eingebunden werden, oder die Homepage liefert direkt das Thymeleaf-Template `index.html` aus.
- Da das gesamte UI über WebSockets läuft (`ws://domain/ws/ui`), muss ein vorgeschalteter Reverse-Proxy (z.B. NGINX) WebSocket-Upgrades (`Upgrade: websocket`, `Connection: Upgrade`) zulassen.

## 4. Wichtige Konfigurations-Punkte (`application.yml`)

Für ein reibungsloses Deployment müssen folgende Werte geprüft/geändert werden:
1. `spring.datasource.url` / `username` / `password`: Verbindung zum PostgreSQL 16 (mit `pgvector` Extension).
2. `spring.ai.openai.api-key`: Muss durch einen gültigen OpenRouter/OpenAI-Key ersetzt werden (Stufe 4 failed sonst im LLM-Schritt und verschiebt Dateien in den `dead_letter` Queue).
3. `app.jwt.secret`: Muss für Produktion durch einen langen, sicheren String ausgetauscht werden.
4. `app.storage.path`: Definiert, wo auf der Festplatte die Binärdateien manipulationssicher abgelegt werden.

## 5. Besonderheiten für die KI-Entwicklung

Liebe nachfolgende KI: Wenn du Features erweiterst, beachte strikt folgende Regeln:
- **KEIN Bypassing des ACL:** Jede SQL-Abfrage nach Dokumenten muss mit den ACL-Berechtigungen des Aufrufers verknüpft sein.
- **UI-Erweiterungen:** Füge keine komplexen JavaScript-Logiken im Frontend hinzu. Alle Buttons, Eingabefelder und Listen werden serverseitig in der `UiSession` verarbeitet.
- **Audit Logging:** Wenn du neue Agenten-Funktionen schreibst, logge diese zwingend über den `AgentAuditService`.
