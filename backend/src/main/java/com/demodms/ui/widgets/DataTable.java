package com.demodms.ui.widgets;

import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.Widget;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataTable extends Widget {

    private final ThymeleafRenderer renderer;
    
    @Getter @Setter
    private List<String> columns = new ArrayList<>();
    
    @Getter @Setter
    private List<List<String>> rows = new ArrayList<>();

    public DataTable(String id, ThymeleafRenderer renderer) {
        super(id);
        this.renderer = renderer;
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        // Table row click handling could be implemented here
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("columns", columns);
        vars.put("rows", rows);
        return renderer.renderFragment("widgets", "dataTable", vars);
    }
}
