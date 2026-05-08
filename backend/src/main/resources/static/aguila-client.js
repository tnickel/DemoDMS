/**
 * aguila-client.js - Minimal WebSocket UI Engine Client (< 5KB)
 * Rendert keinen eigenen State, delegiert Events an den Server und patcht den DOM.
 */

const AguilaClient = {
    socket: null,
    
    init: function() {
        // Verbinde mit dem WebSocket.
        // TODO: In Produktion Token aus LocalStorage oder Cookie lesen.
        // Für den Demo-Auth-Flow holen wir das Token via prompt oder login form.
        // Wir setzen erstmal ein dummy token voraus oder lassen es leer für öffentliche routes (falls konfiguriert).
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        let wsUrl = `${protocol}//${window.location.host}/ws/ui`;
        
        const token = localStorage.getItem('jwt_token');
        if (token) {
            wsUrl += '?token=' + encodeURIComponent(token);
        }

        this.socket = new WebSocket(wsUrl);

        this.socket.onopen = () => {
            console.log('aguila: Verbunden.');
        };

        this.socket.onmessage = (event) => {
            try {
                const payload = JSON.parse(event.data);
                this.handleServerAction(payload);
            } catch (e) {
                console.error("Fehler beim Parsen der Server-Nachricht", e);
            }
        };

        this.socket.onclose = () => {
            console.log('aguila: Verbindung getrennt.');
            document.getElementById('app').innerHTML = `
                <div class="alert alert-danger text-center mt-5">
                    <strong>Verbindung verloren!</strong> Bitte lade die Seite neu.
                </div>
            `;
        };

        this.setupEventDelegation();
    },

    handleServerAction: function(payload) {
        if (payload.action === 'update') {
            const el = document.getElementById(payload.targetId);
            if (el) {
                // Einfaches DOM Patching (outerHTML ersetzt das Element komplett)
                el.outerHTML = payload.html;
            } else {
                console.warn(`Element mit ID ${payload.targetId} nicht gefunden zum updaten.`);
            }
        }
    },

    sendEvent: function(eventType, widgetId, valuePayload = {}) {
        if (!this.socket || this.socket.readyState !== WebSocket.OPEN) return;
        
        const eventMsg = {
            eventType: eventType,
            widgetId: widgetId,
            ...valuePayload
        };
        
        this.socket.send(JSON.stringify(eventMsg));
    },

    setupEventDelegation: function() {
        // Clicks abfangen (Buttons, Links)
        document.body.addEventListener('click', (e) => {
            const downloadTarget = e.target.closest('[data-aguila-download]');
            if (downloadTarget) {
                e.preventDefault();
                const url = downloadTarget.getAttribute('href');
                const token = localStorage.getItem('jwt_token');
                
                // Wir fügen den Token als Query-Parameter an die URL an
                const separator = url.includes('?') ? '&' : '?';
                window.location.href = url + separator + 'token=' + token;
                return;
            }

            const target = e.target.closest('[data-aguila-click]');
            if (target) {
                e.preventDefault();
                e.stopPropagation();
                const widgetId = target.getAttribute('id');
                // Lese eventuelle Form-Daten aus
                const payload = {};
                
                // Dataset-Attribute übernehmen (hilfreich für data-action, data-id etc.)
                payload.dataset = {...target.dataset};

                if (target.dataset.aguilaInclude) {
                    const includeEl = document.getElementById(target.dataset.aguilaInclude);
                    if (includeEl) {
                        payload.value = includeEl.value;
                    }
                }
                if (target.dataset.aguilaForm) {
                    const formEl = document.getElementById(target.dataset.aguilaForm);
                    if (formEl) {
                        const formData = {};
                        formEl.querySelectorAll('input, select, textarea').forEach(input => {
                            if (input.id) formData[input.id] = input.value;
                            if (input.name) formData[input.name] = input.value;
                        });
                        payload.formData = formData;
                    }
                }
                this.sendEvent('click', widgetId, payload);
            }
        });

        // Inputs abfangen (Live-Suche, Typing)
        document.body.addEventListener('input', (e) => {
            const target = e.target.closest('[data-aguila-input]');
            if (target) {
                const widgetId = target.getAttribute('id');
                this.sendEvent('input', widgetId, { value: e.target.value });
            }
        });
        
        // Change abfangen (Selects, Checkboxes)
        document.body.addEventListener('change', (e) => {
            const target = e.target.closest('[data-aguila-change]');
            if (target) {
                const widgetId = target.getAttribute('id');
                const value = target.type === 'checkbox' ? target.checked : target.value;
                this.sendEvent('change', widgetId, { value: value });
            }
        });
    }
};

// Start
document.addEventListener('DOMContentLoaded', () => {
    AguilaClient.init();
});
