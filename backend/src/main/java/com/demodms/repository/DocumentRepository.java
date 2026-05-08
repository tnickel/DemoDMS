package com.demodms.repository;

import com.demodms.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findByFolderId(UUID folderId);

    long countByFolderId(UUID folderId);

    @Query("SELECT d FROM Document d WHERE d.folder IS NULL")
    List<Document> findRootDocuments();

    @Query("SELECT d.id FROM Document d")
    List<UUID> findAllDocumentIds();

    @Query("SELECT d FROM Document d WHERE d.id IN :ids")
    List<Document> findByIdIn(@Param("ids") List<UUID> ids);
}
