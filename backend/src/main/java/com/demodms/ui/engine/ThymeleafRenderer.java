package com.demodms.ui.engine;

import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.util.Map;

@Service
public class ThymeleafRenderer {

    private final SpringTemplateEngine templateEngine;

    public ThymeleafRenderer(SpringTemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    /**
     * Rendert ein einzelnes Fragment aus einer Template-Datei mit den übergebenen Variablen.
     * @param template Name des Templates (z.B. "widgets")
     * @param fragment Name des Fragments (z.B. "textInput")
     * @param variables Map mit Variablen für den Thymeleaf-Kontext
     * @return HTML-String
     */
    public String renderFragment(String template, String fragment, Map<String, Object> variables) {
        Context context = new Context();
        if (variables != null) {
            context.setVariables(variables);
        }
        // In Thymeleaf 3 müssen wir den korrekten DOM-Selector für das Attribut th:fragment verwenden.
        // Der Selector "[th:fragment='Name']" oder "//*[@th:fragment='Name']" wählt exakt das Fragment aus.
        String selector = "[th:fragment='" + fragment + "']";
        return templateEngine.process(template, java.util.Set.of(selector), context);
    }
}
