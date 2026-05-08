package com.demodms.ui.engine;

import com.demodms.service.DocumentService;
import com.demodms.repository.FolderRepository;
import com.demodms.repository.HotFolderRepository;
import com.demodms.repository.AgentAuditLogRepository;
import com.demodms.service.ConfigService;
import com.demodms.service.ai.RagService;
import com.demodms.ui.views.AiAssistantView;
import com.demodms.ui.views.DashboardView;
import com.demodms.ui.views.ExplorerView;
import com.demodms.ui.views.SearchView;
import com.demodms.ui.views.automation.HotFolderConfigView;
import com.demodms.ui.views.automation.AgentMonitorView;
import com.demodms.ui.widgets.AppShell;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class UiEngineWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final ThymeleafRenderer thymeleafRenderer;
    private final DocumentService documentService;
    private final FolderRepository folderRepository;
    private final HotFolderRepository hotFolderRepository;
    private final AgentAuditLogRepository agentAuditLogRepository;
    private final ConfigService configService;
    private final RagService ragService;
    
    private final Map<String, UiSession> activeSessions = new ConcurrentHashMap<>();
    
    // Wir benötigen eine Factory/Service, um die Session initial mit Views auszustatten.
    // Fürs Erste mocken wir das Verhalten oder nutzen eine Dependency.

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        UUID userId = (UUID) session.getAttributes().get("userId");
        log.info("UI WebSocket verbunden: Session {}, User {}", session.getId(), userId);
        
        UiSession uiSession = new UiSession(session.getId(), userId, session, objectMapper);
        activeSessions.put(session.getId(), uiSession);
        
        // Initialisiere die AppShell
        AppShell appShell = new AppShell("app", thymeleafRenderer);
        uiSession.registerWidget(appShell);
        
        // Initialisiere Dashboard
        DashboardView dashboardView = new DashboardView("view-dashboard", thymeleafRenderer, documentService);
        appShell.setActiveView("dashboard", dashboardView);
        
        uiSession.setGlobalNavigationHandler(navId -> {
            if ("nav-dashboard".equals(navId)) {
                appShell.setActiveView("dashboard", new DashboardView("view-dashboard", thymeleafRenderer, documentService));
            } else if ("nav-explorer".equals(navId)) {
                appShell.setActiveView("explorer", new ExplorerView("view-explorer", thymeleafRenderer, documentService, folderRepository));
            } else if ("nav-search".equals(navId)) {
                appShell.setActiveView("search", new SearchView("view-search", thymeleafRenderer, documentService));
            } else if ("nav-hotfolders".equals(navId)) {
                appShell.setActiveView("hotfolders", new HotFolderConfigView("view-hotfolders", thymeleafRenderer, hotFolderRepository, folderRepository));
            } else if ("nav-monitor".equals(navId)) {
                appShell.setActiveView("monitor", new AgentMonitorView("view-monitor", thymeleafRenderer, agentAuditLogRepository));
            } else if ("nav-ai".equals(navId)) {
                appShell.setActiveView("ai", new AiAssistantView("view-ai", thymeleafRenderer, configService, ragService));
            }
            uiSession.pushUpdates();
        });
        
        // Initialer Push
        uiSession.pushUpdates();
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        log.debug("Empfange UI-Event: {}", payload);
        
        try {
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            log.info("DEBUG: UI-Event empfangen: {}", event);
            UiSession uiSession = activeSessions.get(session.getId());
            if (uiSession != null) {
                uiSession.handleEvent(event);
            }
        } catch (Exception e) {
            log.error("Fehler bei der Event-Verarbeitung", e);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("UI WebSocket getrennt: Session {}", session.getId());
        activeSessions.remove(session.getId());
    }
}
