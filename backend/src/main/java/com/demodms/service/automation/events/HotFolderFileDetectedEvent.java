package com.demodms.service.automation.events;

import com.demodms.model.HotFolder;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.nio.file.Path;

@Getter
public class HotFolderFileDetectedEvent extends ApplicationEvent {

    private final HotFolder hotFolder;
    private final Path file;

    public HotFolderFileDetectedEvent(Object source, HotFolder hotFolder, Path file) {
        super(source);
        this.hotFolder = hotFolder;
        this.file = file;
    }
}
