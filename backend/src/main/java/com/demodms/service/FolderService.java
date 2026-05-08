package com.demodms.service;

import com.demodms.model.Folder;
import com.demodms.model.User;
import com.demodms.repository.FolderRepository;
import com.demodms.repository.UserRepository;
import com.demodms.util.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FolderService {

    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    @Transactional
    public Folder create(String name, UUID parentId, UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User", userId));
        Folder parent = null;
        if (parentId != null) {
            parent = folderRepository.findById(parentId)
                .orElseThrow(() -> ApiException.notFound("Folder", parentId));
        }
        Folder folder = Folder.builder().name(name).parent(parent).createdBy(user).build();
        folder = folderRepository.save(folder);
        
        if (parent != null) {
            parent.getChildren().add(folder);
        }
        
        auditService.log(userId, "create", "FOLDER", folder.getId());
        return folder;
    }

    @Transactional(readOnly = true)
    public Folder getById(UUID id) {
        return folderRepository.findById(id).orElseThrow(() -> ApiException.notFound("Folder", id));
    }

    @Transactional(readOnly = true)
    public List<Folder> getRootFolders() {
        return folderRepository.findRootFolders();
    }

    @Transactional(readOnly = true)
    public List<Folder> getChildren(UUID parentId) {
        return folderRepository.findByParentId(parentId);
    }

    @Transactional
    public Folder rename(UUID folderId, String newName, UUID userId) {
        Folder folder = getById(folderId);
        folder.setName(newName);
        folder = folderRepository.save(folder);
        auditService.log(userId, "update", "FOLDER", folderId);
        return folder;
    }

    @Transactional
    public void delete(UUID folderId, UUID userId) {
        Folder folder = getById(folderId);
        if (!folder.getChildren().isEmpty() || !folder.getDocuments().isEmpty()) {
            throw ApiException.conflict("Ordner ist nicht leer.");
        }
        folderRepository.delete(folder);
        auditService.log(userId, "delete", "FOLDER", folderId);
    }
}
