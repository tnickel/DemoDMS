package com.demodms.ui.config;

import com.demodms.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtWebSocketInterceptor implements HandshakeInterceptor {

    private final AuthService authService;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        
        // Versuche Token aus dem Query-Parameter zu lesen (ws://.../ws/ui?token=XYZ)
        String query = request.getURI().getQuery();
        if (query != null && query.contains("token=")) {
            String token = query.split("token=")[1].split("&")[0];
            try {
                UUID userId = authService.validateToken(token);
                if (userId != null) {
                    attributes.put("userId", userId);
                    log.debug("WebSocket Handshake erfolgreich für User {}", userId);
                    return true;
                }
            } catch (Exception e) {
                log.warn("Ungültiges WebSocket Token: {}", e.getMessage());
            }
        }
        
        log.warn("WebSocket Handshake abgelehnt: Kein gültiges Token.");
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // Nichts zu tun
    }
}
