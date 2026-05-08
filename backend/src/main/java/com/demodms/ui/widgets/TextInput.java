package com.demodms.ui.widgets;

import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.Widget;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class TextInput extends Widget {

    private final ThymeleafRenderer renderer;
    
    @Getter @Setter
    private String label;
    
    @Getter @Setter
    private String value = "";
    
    @Getter @Setter
    private String placeholder = "";
    
    @Getter @Setter
    private String error;
    
    @Getter @Setter
    private boolean disabled = false;
    
    @Setter
    private Consumer<String> onInputListener;

    public TextInput(String id, ThymeleafRenderer renderer) {
        super(id);
        this.renderer = renderer;
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        if ("input".equals(eventType) || "change".equals(eventType)) {
            String newValue = (String) payload.get("value");
            System.out.println("DEBUG: TextInput " + getId() + " received " + eventType + ": " + newValue);
            if (newValue != null && !newValue.equals(this.value)) {
                this.value = newValue;
                this.error = null; // Reset error on input
                if (onInputListener != null) {
                    onInputListener.accept(this.value);
                }
            }
        }
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("label", label);
        vars.put("value", value);
        vars.put("placeholder", placeholder);
        vars.put("error", error);
        vars.put("disabled", disabled);
        return renderer.renderFragment("widgets", "textInput", vars);
    }
}
