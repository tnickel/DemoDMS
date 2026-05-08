package com.demodms.repository;

import com.demodms.model.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface FolderRepository extends JpaRepository<Folder, UUID> {

    List<Folder> findByParentId(UUID parentId);

    @Query("SELECT f FROM Folder f WHERE f.parent IS NULL")
    List<Folder> findRootFolders();
}
