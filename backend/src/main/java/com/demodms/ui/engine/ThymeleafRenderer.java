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
        // Thymeleaf 3 nutzt die Syntax "~{template :: fragment}" nicht mehr direkt in der Engine API
        // Wir übergeben den Selector direkt.
        // Bei SpringTemplateEngine + Thymeleaf 3 gibt es den process mit Fragment-Selector.
        return templateEngine.process(template, java.util.Set.of(fragment), context);
    }
}
