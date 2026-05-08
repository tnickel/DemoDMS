package com.demodms.service;

import com.demodms.model.Folder;
import com.demodms.model.User;
import com.demodms.util.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
@Transactional
class FolderServiceTest {

    @Autowired private FolderService folderService;
    @Autowired private AuthService authService;

    @Test
    @DisplayName("Ordner erstellen - Erfolg")
    void createFolderSuccess() {
        User user = authService.register("folderuser", "folder@test.de", "pass123");
        Folder root = folderService.create("RootFolder", null, user.getId());

        assertNotNull(root.getId());
        assertEquals("RootFolder", root.getName());
        assertEquals(user.getId(), root.getCreatedBy().getId());
    }

    @Test
    @DisplayName("Unterordner erstellen - Erfolg")
    void createSubFolderSuccess() {
        User user = authService.register("subfolderuser", "subfolder@test.de", "pass123");
        Folder root = folderService.create("Root", null, user.getId());
        Folder sub = folderService.create("Sub", root.getId(), user.getId());

        assertNotNull(sub.getId());
        assertEquals(root.getId(), sub.getParent().getId());
    }

    @Test
    @DisplayName("Ordner umbenennen - Erfolg")
    void renameFolderSuccess() {
        User user = authService.register("renameuser", "rename@test.de", "pass123");
        Folder folder = folderService.create("OldName", null, user.getId());
        
        Folder renamed = folderService.rename(folder.getId(), "NewName", user.getId());
        assertEquals("NewName", renamed.getName());
    }

    @Test
    @DisplayName("Ordner löschen - Erfolg")
    void deleteFolderSuccess() {
        User user = authService.register("deleteuser", "delete@test.de", "pass123");
        Folder folder = folderService.create("DeleteMe", null, user.getId());
        
        folderService.delete(folder.getId(), user.getId());
        assertThrows(ApiException.class, () -> folderService.getById(folder.getId()));
    }

    @Test
    @DisplayName("Löschen eines nicht leeren Ordners schlägt fehl")
    void deleteNonEmptyFolderFails() {
        User user = authService.register("nonemptyuser", "nonempty@test.de", "pass123");
        Folder root = folderService.create("Parent", null, user.getId());
        folderService.create("Child", root.getId(), user.getId());

        assertThrows(ApiException.class, () -> folderService.delete(root.getId(), user.getId()));
    }
}
