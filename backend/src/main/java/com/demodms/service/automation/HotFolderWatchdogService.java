package com.demodms.service.automation;

import com.demodms.model.HotFolder;
import com.demodms.repository.HotFolderRepository;
import com.demodms.service.automation.events.HotFolderFileDetectedEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;

@Service
@RequiredArgsConstructor
@Slf4j
@Profile("!test")
public class HotFolderWatchdogService {

    private final HotFolderRepository hotFolderRepository;
    private final ApplicationEventPublisher eventPublisher;

    private WatchService watchService;
    private final Map<WatchKey, HotFolder> keys = new ConcurrentHashMap<>();
    private volatile boolean running = true;

    @PostConstruct
    public void init() {
        try {
            watchService = FileSystems.getDefault().newWatchService();
            List<HotFolder> activeFolders = hotFolderRepository.findByActiveTrue();
            for (HotFolder folder : activeFolders) {
                registerFolder(folder);
            }
        } catch (IOException e) {
            log.error("Fehler beim Initialisieren des WatchService", e);
        }
    }
    
    @EventListener(ApplicationReadyEvent.class)
    @Async
    public void onApplicationReady() {
        startWatching();
    }

    private void registerFolder(HotFolder folder) {
        try {
            Path path = Paths.get(folder.getPath());
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }
            // Überwache auf neue Dateien
            WatchKey key = path.register(watchService, StandardWatchEventKinds.ENTRY_CREATE);
            keys.put(key, folder);
            log.info("Hot-Folder registriert: {} ({})", folder.getName(), folder.getPath());
        } catch (IOException e) {
            log.error("Fehler beim Registrieren von Hot-Folder {}", folder.getPath(), e);
        }
    }

    public void startWatching() {
        log.info("Hot-Folder Watchdog gestartet...");
        while (running) {
            WatchKey key;
            try {
                key = watchService.take();
            } catch (InterruptedException x) {
                return;
            }

            HotFolder folder = keys.get(key);
            if (folder == null) {
                continue;
            }

            for (WatchEvent<?> event : key.pollEvents()) {
                WatchEvent.Kind<?> kind = event.kind();
                if (kind == StandardWatchEventKinds.OVERFLOW) {
                    continue;
                }

                @SuppressWarnings("unchecked")
                WatchEvent<Path> ev = (WatchEvent<Path>) event;
                Path filename = ev.context();
                Path child = Paths.get(folder.getPath()).resolve(filename);

                log.info("Neue Datei erkannt in Hot-Folder {}: {}", folder.getName(), child);

                // Verschiebe in Temp-Ordner zur Verarbeitung, um Doppelverarbeitung/Locking zu vermeiden
                try {
                    Path tempDir = Paths.get(folder.getPath(), ".processing");
                    if (!Files.exists(tempDir)) Files.createDirectories(tempDir);
                    
                    Path target = tempDir.resolve(filename);
                    
                    // Simple wait loop for file lock (OS might still be writing)
                    waitForFile(child);
                    
                    Files.move(child, target, StandardCopyOption.REPLACE_EXISTING);
                    
                    // Event asynchron feuern
                    eventPublisher.publishEvent(new HotFolderFileDetectedEvent(this, folder, target));
                } catch (Exception e) {
                    log.error("Fehler beim Vorbereiten der Datei {}", child, e);
                }
            }

            boolean valid = key.reset();
            if (!valid) {
                keys.remove(key);
                if (keys.isEmpty()) {
                    break;
                }
            }
        }
    }

    private void waitForFile(Path file) throws InterruptedException {
        int retries = 0;
        while (retries < 10) {
            try {
                // Versuche die Datei zum Schreiben zu öffnen (exklusiv)
                Files.newOutputStream(file, StandardOpenOption.APPEND).close();
                return; // Erfolg!
            } catch (IOException e) {
                Thread.sleep(500);
                retries++;
            }
        }
    }

    @PreDestroy
    public void destroy() {
        running = false;
        try {
            if (watchService != null) {
                watchService.close();
            }
        } catch (IOException e) {
            log.error("Fehler beim Schließen des WatchService", e);
        }
    }
}
