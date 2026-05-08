package com.demodms.ui.widgets;

import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.Widget;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class SelectBox extends Widget {

    private final ThymeleafRenderer renderer;
    private String label;
    private Map<String, String> options = new LinkedHashMap<>();
    private String value = "";
    private Consumer<String> onChangeListener;

    public SelectBox(String id, ThymeleafRenderer renderer, String label) {
        super(id);
        this.renderer = renderer;
        this.label = label;
    }

    public void setOptions(Map<String, String> options) {
        this.options = options;
        markDirty();
    }
    
    public void addOption(String value, String text) {
        this.options.put(value, text);
        markDirty();
    }

    public void setValue(String value) {
        this.value = value;
        markDirty();
    }

    public String getValue() {
        return value;
    }

    public void setOnChangeListener(Consumer<String> listener) {
        this.onChangeListener = listener;
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        if ("change".equals(eventType) && payload.containsKey("value")) {
            this.value = (String) payload.get("value");
            if (onChangeListener != null) {
                onChangeListener.accept(this.value);
            }
        }
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("label", label);
        vars.put("options", options);
        vars.put("value", value);
        
        // Direkter HTML String für das Widget (alternativ zu templates/widgets.html)
        StringBuilder html = new StringBuilder();
        html.append("<div class=\"mb-3\">");
        if (label != null && !label.isEmpty()) {
            html.append("<label for=\"").append(getId()).append("\" class=\"form-label\">").append(label).append("</label>");
        }
        html.append("<select id=\"").append(getId()).append("\" ")
            .append("data-aguila-change=\"true\" ")
            .append("class=\"form-select\">");
            
        // Leere Option falls value leer ist
        if (value == null || value.isEmpty()) {
            html.append("<option value=\"\" selected disabled>Bitte wählen...</option>");
        }
        
        for (Map.Entry<String, String> entry : options.entrySet()) {
            String selected = entry.getKey().equals(value) ? "selected" : "";
            html.append("<option value=\"").append(entry.getKey()).append("\" ").append(selected).append(">")
                .append(entry.getValue())
                .append("</option>");
        }
        
        html.append("</select>");
        html.append("</div>");
        
        return html.toString();
    }
}
