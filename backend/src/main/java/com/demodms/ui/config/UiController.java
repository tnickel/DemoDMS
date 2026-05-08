package com.demodms.ui.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class UiController {

    // Da index.html in src/main/resources/static/ liegt, wird es von Spring Boot automatisch serviert.
    // Aber für sauberes Routing definieren wir einen Endpoint für / 
    
    @GetMapping("/")
    public String index() {
        return "redirect:/index.html";
    }
}
