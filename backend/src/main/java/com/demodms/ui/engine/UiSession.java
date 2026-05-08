package com.demodms.ui.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RequiredArgsConstructor
@Slf4j
public class UiSession {

    @Getter
    private final String sessionId;
    @Getter
    private final UUID userId;
    private final WebSocketSession webSocketSession;
    private final ObjectMapper objectMapper;

    // Registrierte Widgets für diese Session (Zustand im RAM)
    private final Map<String, Widget> widgets = new ConcurrentHashMap<>();

    public void registerWidget(Widget widget) {
        widget.setUiSession(this);
        widgets.put(widget.getId(), widget);
    }

    public void unregisterWidget(String widgetId) {
        widgets.remove(widgetId);
    }

    public void handleEvent(Map<String, Object> event) {
        String widgetId = (String) event.get("widgetId");
        String eventType = (String) event.get("eventType");
        
        // Globale Navigation (nav-dashboard, nav-explorer etc.)
        if ("click".equals(eventType) && widgetId != null && widgetId.startsWith("nav-")) {
            if (globalNavigationHandler != null) {
                globalNavigationHandler.accept(widgetId);
            }
            return;
        }
        
        if (widgetId != null) {
            Widget targetWidget = widgets.get(widgetId);
            
            // Fallback für Sub-Elemente, z.B. view-explorer-folders-folder-123
            if (targetWidget == null) {
                int longestMatch = 0;
                for (Widget w : widgets.values()) {
                    String prefix = w.getId() + "-";
                    if (widgetId.startsWith(prefix) && prefix.length() > longestMatch) {
                        targetWidget = w;
                        longestMatch = prefix.length();
                    }
                }
            }
            
            if (targetWidget != null) {
                targetWidget.handleEvent(eventType, event);
                pushUpdates();
            } else {
                log.warn("Event für unbekanntes Widget {}: {}", widgetId, eventType);
            }
        }
    }

    @Setter
    private java.util.function.Consumer<String> globalNavigationHandler;

    public void pushUpdates() {
        for (Widget widget : widgets.values()) {
            if (widget.isDirty()) {
                String html = widget.render();
                sendPatch(widget.getId(), html);
                widget.setDirty(false);
            }
        }
    }

    public void sendPatch(String targetId, String html) {
        try {
            Map<String, String> payload = Map.of(
                "action", "update",
                "targetId", targetId,
                "html", html
            );
            String json = objectMapper.writeValueAsString(payload);
            synchronized (webSocketSession) {
                if (webSocketSession.isOpen()) {
                    webSocketSession.sendMessage(new TextMessage(json));
                }
            }
        } catch (IOException e) {
            log.error("Fehler beim Senden des UI Patches", e);
        }
    }
}
