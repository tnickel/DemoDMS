package com.demodms.ui.widgets;

import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.Widget;

import java.util.Map;
import java.util.function.Consumer;

public class ToggleSwitch extends Widget {

    private final ThymeleafRenderer renderer;
    private String label;
    private boolean checked = false;
    private String cssClass = "";
    private Consumer<Boolean> onChangeListener;

    public ToggleSwitch(String id, ThymeleafRenderer renderer, String label) {
        super(id);
        this.renderer = renderer;
        this.label = label;
    }

    public void setLabel(String label) {
        this.label = label;
        markDirty();
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
        markDirty();
    }

    public void setCssClass(String cssClass) {
        this.cssClass = cssClass;
        markDirty();
    }

    public void setOnChangeListener(Consumer<Boolean> listener) {
        this.onChangeListener = listener;
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        if ("change".equals(eventType) && payload != null && payload.containsKey("value")) {
            Object valObj = payload.get("value");
            if (valObj instanceof Boolean) {
                this.checked = (Boolean) valObj;
                if (this.onChangeListener != null) {
                    this.onChangeListener.accept(this.checked);
                }
            }
        }
    }

    @Override
    public String render() {
        String checkedAttr = checked ? "checked" : "";
        return "<div class=\"form-check form-switch " + cssClass + "\">" +
               "<input class=\"form-check-input\" type=\"checkbox\" id=\"" + getId() + "\" " +
               "data-aguila-change=\"true\" " + checkedAttr + ">" +
               "<label class=\"form-check-label\" for=\"" + getId() + "\">" + label + "</label>" +
               "</div>";
    }
}
