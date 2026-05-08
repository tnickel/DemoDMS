package com.demodms.repository;

import com.demodms.model.HotFolder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface HotFolderRepository extends JpaRepository<HotFolder, UUID> {
    List<HotFolder> findByActiveTrue();
}
