package com.demodms.controller;
import com.demodms.ui.widgets.FolderTree;
import com.demodms.ui.engine.ThymeleafRenderer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
@RestController
@RequiredArgsConstructor
public class TestController {
    private final ThymeleafRenderer renderer;
    @GetMapping("/api/test-html")
    public String getHtml() {
        FolderTree tree = new FolderTree("test", renderer);
        tree.setFolders(new ArrayList<>());
        return tree.render();
    }
}
