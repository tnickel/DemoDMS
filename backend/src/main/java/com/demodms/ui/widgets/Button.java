package com.demodms.ui.widgets;

import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.Widget;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

public class Button extends Widget {

    private final ThymeleafRenderer renderer;
    
    @Getter @Setter
    private String label;
    
    @Getter @Setter
    private String icon;
    
    @Getter @Setter
    private String cssClass = "btn-primary";
    
    @Getter @Setter
    private boolean disabled = false;
    
    @Setter
    private String formId;

    @Setter
    private java.util.function.Consumer<Map<String, Object>> onClickPayloadListener;

    @Setter
    private Runnable onClickListener;

    public Button(String id, ThymeleafRenderer renderer, String label) {
        super(id);
        this.renderer = renderer;
        this.label = label;
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        if ("click".equals(eventType)) {
            if (!disabled) {
                if (onClickPayloadListener != null) {
                    onClickPayloadListener.accept(payload);
                } else if (onClickListener != null) {
                    onClickListener.run();
                }
            }
        }
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("label", label);
        vars.put("icon", icon);
        vars.put("cssClass", cssClass);
        vars.put("disabled", disabled);
        vars.put("formId", formId);
        return renderer.renderFragment("widgets", "button", vars);
    }
}
